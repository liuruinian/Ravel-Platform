package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.application.apikey.port.ApiKeyLifecycle;
import com.ravel.system.domain.apikey.event.ApiKeyDomainEvent;
import com.ravel.system.domain.apikey.event.ApiKeyGatewaySyncRequested;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;

/** Capture account/tenant changes transactionally. Detect time-driven validity changes even with no writes. */
@Component
public class GatewayAccessWatcher implements ApiKeyLifecycle {
    private static final String CHANGED = """
            SELECT k.id,k.tenant_id,w.desired_version FROM apisix_ak_custom_binds k
              JOIN ravel_api_key_watch w ON k.id=w.id AND k.tenant_id=w.tenant_id
             WHERE k.watched_access IS DISTINCT FROM w.signature
            """;
    private final JdbcTemplate sql;
    private final ApiKeyEventPublisher events;
    private final Clock clock;

    public GatewayAccessWatcher(JdbcTemplate sql, ApiKeyEventPublisher events, Clock clock) {
        this.sql = sql;
        this.events = events;
        this.clock = clock;
    }

    @Override @Transactional(propagation = Propagation.MANDATORY)
    public void userChanged(String tenantId, long userId) {
        request("UserChanged", "AND k.tenant_id=? AND k.user_id=? ORDER BY k.id FOR UPDATE OF k", tenantId, userId);
    }

    @Override @Transactional(propagation = Propagation.MANDATORY)
    public void tenantChanged(String tenantId, String reason) {
        request(reason, "AND k.tenant_id=? ORDER BY k.id FOR UPDATE OF k", tenantId);
    }

    @Scheduled(fixedDelayString = "${ravel.apisix.api-key.access-poll-ms:10000}")
    @Transactional
    public void reconcile() {
        request("AccessChanged", "ORDER BY k.id LIMIT 500 FOR UPDATE OF k SKIP LOCKED");
    }

    private void request(String reason, String scope, Object... arguments) {
        var changed = sql.<ApiKeyDomainEvent>query(CHANGED + scope, (rs, i) ->
                new ApiKeyGatewaySyncRequested(rs.getString("id"), rs.getString("tenant_id"),
                        rs.getLong("desired_version"), reason, clock.instant()), arguments);
        events.append(changed, "access-watcher");
    }
}
