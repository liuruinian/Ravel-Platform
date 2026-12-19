package com.ravel.system.infrastructure.event;

import com.ravel.apisix.client.*;
import com.ravel.apisix.config.ApisixTargets;
import com.ravel.system.application.rbac.user.UserApplicationService;
import com.ravel.system.application.rbac.RbacApplicationService.UserCommand;
import com.ravel.system.application.tenant.command.*;
import com.ravel.system.application.apikey.view.*;
import java.util.UUID;
import com.ravel.system.infrastructure.apikey.gateway.GatewayAccessWatcher;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.ravel.security.context.TenantContext;
import com.ravel.system.application.apikey.*;
import com.ravel.system.application.apikey.command.*;
import com.ravel.system.application.apikey.query.*;
import com.ravel.system.domain.apikey.model.AppKey;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
        "spring.config.import=optional:", "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false", "spring.cloud.nacos.config.import-check.enabled=false",
        "ravel.outbox.poll-delay-ms=3600000", "ravel.apisix.enabled=false", "ravel.outbox.max-attempts=2",
        "ravel.apisix.api-key.kek=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=", "ravel.apisix.api-key.kek-version=v7"
})
class OutboxApiKeyDeliveryTest {
    @Container static final PostgreSQLContainer<?> DATABASE = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", DATABASE::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", DATABASE::getPassword);
        registry.add("spring.flyway.url", DATABASE::getJdbcUrl);
        registry.add("spring.flyway.user", DATABASE::getUsername);
        registry.add("spring.flyway.password", DATABASE::getPassword);
    }


    @Autowired JdbcTemplate sql;
    @Autowired ApiKeyApplicationService keys;
    @Autowired OutboxRelay relay;
    @Autowired GatewayAccessWatcher watcher;
    @Autowired GatewaySyncApplicationService recovery;
    @Autowired GatewaySyncQueryRepository failures;
    @Autowired UserApplicationService users;
    @Autowired com.ravel.system.infrastructure.cleanup.TenantCleanupMapper cleanup;
    @Autowired SuspendTenantCommandHandler suspend;
    @Autowired ActivateTenantCommandHandler activate;
    @MockitoBean ApisixTargets targets;

    private final ApisixAdminClient east = mock(ApisixAdminClient.class);
    private final ApisixAdminClient west = mock(ApisixAdminClient.class);

    @BeforeEach void setup() {
        when(east.targetCode()).thenReturn("east");
        when(west.targetCode()).thenReturn("west");
        when(targets.clients()).thenReturn(List.of(east, west));
        TenantContext.setTenantId("demo");
        sql.update("delete from ravel_api_gateway_sync_attempt");
        sql.update("delete from ravel_outbox_event");
        sql.update("delete from apisix_ak_custom_binds");
        sql.update("update ravel_user set status='ACTIVE', deleted_at=null where tenant_id='demo'");
        sql.update("update ravel_tenant set status='ACTIVE' where id='demo'");
        sql.update("update ravel_tenant_package set expires_at=now()+interval '1 day' where tenant_id='demo'");
    }
    @AfterEach void clearTenant() { TenantContext.clear(); }

    private long boundKey() {
        long id = keys.create(new CreateApiKeyCommand("demo", "shop", "Shop", "shop-api", "admin")).apiKey().id();
        relay.relay();
        verify(east).deleteConsumer("shop-api", "demo");
        long user = sql.queryForObject("select id from ravel_user where tenant_id='demo' and username='admin'", Long.class);
        keys.bind(new BindApiKeyUserCommand("demo", id, user, 0, "admin"));
        return id;
    }

    @Test void partialFailureRetriesOnlyTheFailedTargetAndRestoresContext() {
        boundKey();
        doAnswer(call -> {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
            assertThat(TenantContext.requireTenantId()).isEqualTo("demo");
            assertThat(TenantContext.requireExecutionContext().platformScope()).isFalse();
            return null;
        }).when(east).upsertConsumer(any());
        doThrow(new ApisixRemoteException("APISIX_HTTP_503", true)).doNothing().when(west).upsertConsumer(any());
        TenantContext.setTenantId("platform");
        relay.relay();
        assertThat(TenantContext.getTenantId()).isEqualTo("platform");
        assertThat(latestStatus()).isEqualTo("FAILED");
        retryNow();
        assertThat(latestStatus()).isEqualTo("SUCCEEDED");
        verify(east, times(1)).upsertConsumer(any());
        verify(west, times(2)).upsertConsumer(any());
    }

    @Test void projectionReadFailureIsVisibleAndCanBeRetriedFromTheConsole() {
        boundKey();
        var query = new ListApiGatewaySyncFailuresQuery(1, 20);
        // Simulate a temporarily unavailable read model in the isolated PostgreSQL container.
        sql.execute("ALTER VIEW ravel_api_key_state RENAME TO unavailable_key_view");
        try {
            relay.relay();
        } finally {
            sql.execute("ALTER VIEW unavailable_key_view RENAME TO ravel_api_key_state");
        }
        assertThat(latestStatus()).isEqualTo("FAILED");
        var errors = failures.listFailures(query).items();
        assertThat(errors).hasSize(2).allSatisfy(row -> {
            assertThat(row.lastError()).isEqualTo("APISIX_PROJECTION_FAILED");
            assertThat(row.desiredVersion()).isOne();
        });
        verify(east, never()).upsertConsumer(any());
        verify(west, never()).upsertConsumer(any());
        recovery.retry(new RetryApiKeyGatewaySyncCommand(errors.getFirst().id(), "operator"));
        relay.relay();
        assertThat(latestStatus()).isEqualTo("SUCCEEDED");
        assertThat(failures.listFailures(query).items()).isEmpty();
        verify(east).upsertConsumer(any());
        verify(west).upsertConsumer(any());
    }

    @Test void repeatedErrorsReachDeadLetterAndNeverPersistSensitiveExceptions() {
        boundKey();
        doThrow(new IllegalStateException("do-not-persist-secret")).when(east).upsertConsumer(any());
        relay.relay();
        retryNow();
        assertThat(latestStatus()).isEqualTo("DEAD");
        assertThat(sql.queryForObject("select last_error from ravel_api_gateway_sync_attempt where status='DEAD'", String.class))
                .doesNotContain("do-not-persist-secret");
        verify(west).upsertConsumer(any());
    }

    @Test void olderEventsAlwaysProjectCurrentSecretAndExpiredSubscriptionRevokesConsumers() {
        long id = boundKey();
        var next = keys.rotateSecret(new RotateApiKeySecretCommand("demo", id, 1, "admin"));
        relay.relay();
        verify(east, atLeastOnce()).upsertConsumer(argThat(c ->
                ((java.util.Map<?,?>) c.plugins().get("hmac-auth")).get("secret_key").equals(next.plainSecret())));
        verify(east, never()).upsertConsumer(argThat(c ->
                !((java.util.Map<?,?>) c.plugins().get("hmac-auth")).get("secret_key").equals(next.plainSecret())));
        sql.update("update ravel_tenant_package set expires_at=now()-interval '1 second' where tenant_id='demo'");
        watcher.reconcile();
        relay.relay();
        verify(east, times(2)).deleteConsumer("shop-api", "demo");
        assertThat(latestStatus()).isEqualTo("SUCCEEDED");
    }

    @Test void permanentErrorAndDisabledGatewayDoNotReportSuccessfulDelivery() {
        boundKey();
        when(targets.clients()).thenReturn(List.of());
        relay.relay();
        assertThat(latestStatus()).isEqualTo("PENDING");
        when(targets.clients()).thenReturn(List.of(east, west));
        doThrow(new ApisixRemoteException("APISIX_HTTP_400", false)).when(east).upsertConsumer(any());
        relay.relay();
        assertThat(latestStatus()).isEqualTo("DEAD");
        verify(west).upsertConsumer(any());
    }

    @Test void suspendingTenantOrDisablingUserQueuesRevocationInsideTheCommand() {
        boundKey();
        relay.relay();
        long user = sql.queryForObject("select id from ravel_user where tenant_id='demo' and username='admin'", Long.class);
        users.updateUser(user, new UserCommand(null, null, null, null, null, "DISABLED", null));
        assertThat(latestStatus()).isEqualTo("PENDING");
        relay.relay();
        users.updateUser(user, new UserCommand(null, null, null, null, null, "ACTIVE", null));
        relay.relay();
        suspend.handle(new SuspendTenantCommand("demo"));
        assertThat(latestStatus()).isEqualTo("PENDING");
        relay.relay();
        verify(east, times(3)).deleteConsumer("shop-api", "demo");
        activate.handle(new ActivateTenantCommand("demo"));
        relay.relay();
        verify(west, times(3)).upsertConsumer(any());
        users.deleteUser(user);
        relay.relay();
        verify(west, times(4)).deleteConsumer("shop-api", "demo");
    }

    @Test void replayRequiresADeadLetterAndKeepsSuccessfulTargetsIntact() {
        boundKey();
        doThrow(new ApisixRemoteException("APISIX_HTTP_401", false)).doNothing().when(east).upsertConsumer(any());
        relay.relay();
        var query = new ListApiGatewaySyncFailuresQuery(1, 20);
        var page = failures.listFailures(query);
        assertThat(page.items()).singleElement().satisfies(row -> {
            assertThat(row.targetCode()).isEqualTo("east");
            assertThat(row.status()).isEqualTo("DEAD");
        });
        UUID id = page.items().getFirst().id();
        assertThatThrownBy(() -> recovery.retry(new RetryApiKeyGatewaySyncCommand(id, "operator")))
                .isInstanceOf(IllegalArgumentException.class);
        recovery.replay(new ReplayApiKeyGatewayDeadLetterCommand(id, "operator"));
        assertThatThrownBy(() -> recovery.replay(new ReplayApiKeyGatewayDeadLetterCommand(id, "operator")))
                .isInstanceOf(IllegalArgumentException.class);
        relay.relay();
        verify(east, times(2)).upsertConsumer(any());
        verify(west).upsertConsumer(any());
        assertThat(failures.listFailures(query).items()).isEmpty();
        assertThat(latestStatus()).isEqualTo("SUCCEEDED");
    }

    @Test void targetSnapshotIsTransactionalAndTransientErrorsRecoverWhileOtherTargetIsTerminal() {
        boundKey();
        assertThat(sql.queryForObject("select count(*) from ravel_api_gateway_sync_attempt where status='PENDING'", Long.class))
                .isEqualTo(2);
        doThrow(new ApisixRemoteException("APISIX_HTTP_401", false)).when(east).upsertConsumer(any());
        doThrow(new ApisixRemoteException("APISIX_HTTP_503", true)).doNothing().when(west).upsertConsumer(any());
        relay.relay();
        assertThat(latestStatus()).isEqualTo("FAILED");
        var failure = failures.listFailures(new ListApiGatewaySyncFailuresQuery(1, 20)).items().getFirst();
        recovery.retry(new RetryApiKeyGatewaySyncCommand(failure.id(), "operator"));
        relay.relay();
        verify(east).upsertConsumer(any());
        verify(west, times(2)).upsertConsumer(any());
        assertThat(latestStatus()).isEqualTo("DEAD");
        assertThat(sql.queryForList("select event_type from ravel_outbox_event where aggregate_type='GatewayDelivery'", String.class))
                .containsExactlyInAnyOrder("ApiKeyGatewaySyncDeadLettered", "ApiKeyGatewaySyncFailed");
    }

    @Test void retentionBlocksUntilRevocationAndPreservesUniqueAppKeyWithoutSecret() {
        boundKey();
        relay.relay();
        sql.update("update ravel_tenant set status='DELETED',deleted_at=now()-interval '31 days',purge_after=now()-interval '1 day' where id='demo'");
        try {
            watcher.reconcile();
            assertThat(cleanup.selectDueTenants(10)).isEmpty();
            relay.relay();
            assertThat(cleanup.selectDueTenants(10)).hasSize(1);
            cleanup.purgeApiKeyGrants("demo");
            cleanup.anonymizeApiKeys("demo");
            assertThat(sql.queryForObject("select secret_key from apisix_ak_custom_binds where app_key='shop-api' and del_flag='1'", String.class))
                    .isEqualTo("AK:removed");
        } finally {
            sql.update("update ravel_tenant set status='ACTIVE',deleted_at=null,purge_after=null where id='demo'");
        }
    }

    @Test void releasesAbandonedClaimsWithoutAcceptingTheExpiredOwner() {
        boundKey();
        sql.update("update ravel_outbox_event set status='PUBLISHING', claim_token='old', claimed_at=now()-interval '6 minutes' where status='NEW'");
        relay.relay();
        assertThat(latestStatus()).isEqualTo("SUCCEEDED");
        verify(west).upsertConsumer(any());
    }

    private void retryNow() {
        sql.update("update ravel_outbox_event set next_retry_at=now() where status='FAILED'");
        relay.relay();
    }

    private String latestStatus() {
        return sql.queryForObject("select sync_status from ravel_gateway_sync_state where aggregate_type='ApiKey'", String.class);
    }
}
