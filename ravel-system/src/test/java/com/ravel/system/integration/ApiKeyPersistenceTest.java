package com.ravel.system.integration;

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
        "ravel.outbox.poll-delay-ms=3600000", "ravel.apisix.enabled=false",
        "ravel.apisix.api-key.kek=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=", "ravel.apisix.api-key.kek-version=v7"
})
class ApiKeyPersistenceTest {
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
    @Autowired ApiKeyAuthorizationApplicationService authorizations;
    @Autowired ApiKeyQueryRepository queries;

    @BeforeEach void tenant() { TenantContext.setTenantId("demo"); }
    @AfterEach void clear() { TenantContext.clear(); }

    @Test void insertAndOutboxAndAuditAreAtomic() {
        var result = keys.create(new CreateApiKeyCommand("demo", "acme", "Acme", "acme-app", "admin"));
        assertThat(result.toString()).doesNotContain(result.plainSecret());
        long id = result.apiKey().id();
        assertThat(sql.queryForObject("select count(*) from apisix_ak_custom_binds where id=? and secret_key like 'AK:v7:%'", Integer.class, id)).isOne();
        var found = queries.find(new GetApiKeyDetailQuery("demo", id));
        assertThat(found.appKey()).isEqualTo("acme-app");
        assertThat(sql.queryForObject("select payload::text from ravel_outbox_event where aggregate_type='ApiKey' and aggregate_id=?", String.class, Long.toString(id)))
                .doesNotContain("AK:v7:", result.plainSecret());
        assertThat(sql.queryForObject("select count(*) from ravel_audit_event where resource_id=? and tenant_id='demo'", Integer.class, Long.toString(id))).isOne();
        assertThatThrownBy(() -> keys.create(new CreateApiKeyCommand("demo", "again", "Other", "acme-app", "admin"))).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> queries.list(new ListApiKeysQuery("platform"))).isInstanceOf(RuntimeException.class);
    }

    @Test void optimisticGrantVersionSurvivesEmptyReplacement() {
        long id = keys.create(new CreateApiKeyCommand("demo", "grant", "Grant", "grant-key", "admin")).apiKey().id();
        var command = new ReplaceApiKeyRouteGrantsCommand("demo", id, List.of(), 0, "admin");
        assertThat(authorizations.replace(command).version()).isOne();
        assertThatThrownBy(() -> authorizations.replace(command)).hasMessageContaining("version");
    }

    @Test void databaseRollsBackWhenEventCannotBeInserted() {
        sql.execute("alter table ravel_outbox_event add constraint fail_test check (payload->>'appKey' is distinct from 'rollback-key')");
        try {
            assertThatThrownBy(() -> keys.create(new CreateApiKeyCommand("demo", "rollback", "Rollback", "rollback-key", "admin"))).isInstanceOf(RuntimeException.class);
            assertThat(sql.queryForObject("select count(*) from apisix_ak_custom_binds where app_key='rollback-key'", Integer.class)).isZero();
        } finally {
            sql.execute("alter table ravel_outbox_event drop constraint fail_test");
        }
    }

    @Test void profileBindingAndDeletionRespectScopeAndOptimisticVersion() {
        long user = sql.queryForObject("SELECT id FROM ravel_user WHERE tenant_id='demo' AND username='admin'", Long.class);
        long id = keys.create(new CreateApiKeyCommand("demo", "flow", "Acme", "flow-key", "admin")).apiKey().id();
        var updated = keys.update(new UpdateApiKeyProfileCommand("demo", id,
                new ApiKeyProfile("flow", "Updated", "Partner", "Bob", "", "", "", "Private note"), 0, "admin"));
        assertThat(updated.customerName()).isEqualTo("Updated");
        var bound = keys.bind(new BindApiKeyUserCommand("demo", id, user, 1, "admin"));
        assertThat(bound.userId()).isEqualTo(user);
        assertThat(bound.bindBy()).isEqualTo("admin");
        assertThatThrownBy(() -> keys.disable(new DisableApiKeyCommand("demo", id, 1, "admin"))).hasMessageContaining("version");
        assertThatThrownBy(() -> keys.delete(new DeleteApiKeyCommand("demo", id, 2, "admin"))).hasMessageContaining("unbound");
        TenantContext.withTenant("platform", () -> assertThatThrownBy(() -> keys.rotateSecret(
                new RotateApiKeySecretCommand("platform", id, 2, "admin"))).hasMessageContaining("not found"));
        assertThat(keys.unbind(new UnbindApiKeyUserCommand("demo", id, 2, "admin")).userId()).isNull();
        keys.delete(new DeleteApiKeyCommand("demo", id, 3, "admin"));
        assertThatThrownBy(() -> queries.find(new GetApiKeyDetailQuery("demo", id))).hasMessageContaining("not found");
        assertThatThrownBy(() -> keys.create(new CreateApiKeyCommand("demo", "flow", "Acme", "flow-key", "admin")))
                .hasMessageContaining("already exists");
    }

    @Test void rejectsNonPortableConsumerNames() {
        for (String invalid : List.of("a.b", "a:b", "a@b")) {
            assertThatThrownBy(() -> AppKey.of(invalid)).isInstanceOf(IllegalArgumentException.class);
        }
    }
}
