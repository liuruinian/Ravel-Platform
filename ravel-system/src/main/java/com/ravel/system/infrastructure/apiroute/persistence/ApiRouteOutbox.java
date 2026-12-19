package com.ravel.system.infrastructure.apiroute.persistence;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.domain.apikey.event.ApiKeyDomainEvent;
import com.ravel.system.domain.apikey.event.ApiKeyGatewaySyncRequested;
import com.ravel.system.domain.apiroute.event.ApiRouteReconcileRequested;
import com.ravel.system.infrastructure.apikey.event.GatewayAudit;
import com.ravel.system.infrastructure.apikey.gateway.GatewaySyncAttempts;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/** Publish the route change and invalidate every affected consumer in the same transaction as the catalog. */
@Component
public class ApiRouteOutbox {
    private final JdbcTemplate sql;
    private final OutboxEventMapper outbox;
    private final ObjectMapper json;
    private final GatewayAudit audit;
    private final GatewaySyncAttempts attempts;
    private final ApiKeyEventPublisher keys;

    public ApiRouteOutbox(JdbcTemplate sql, OutboxEventMapper outbox, ObjectMapper json, GatewayAudit audit,
                           GatewaySyncAttempts attempts, ApiKeyEventPublisher keys) {
        this.sql = sql;
        this.outbox = outbox;
        this.json = json;
        this.audit = audit;
        this.attempts = attempts;
        this.keys = keys;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(ApiRouteReconcileRequested event, String actor) {
        String id = UUID.randomUUID().toString();
        String type = event.getClass().getSimpleName();
        try {
            outbox.insertEvent(id, null, "ApiRoute", event.aggregateId(), type, 1,
                    json.writeValueAsString(event), "NEW", 0, event.occurredAt());
        } catch (JsonProcessingException failure) {
            throw new IllegalStateException("Cannot serialize route event", failure);
        }
        attempts.initialize(id, "ApiRoute", event.aggregateId(), event.desiredVersion());
        audit.append(null, actor, type + "." + event.status(), "ApiRoute", event.aggregateId(), null, "SUCCESS", null);
        long route = Long.parseLong(event.aggregateId());
        if (event.revokeGrants()) {
            // Keep key -> grant lock ordering consistent with API-Key authorization edits.
            sql.queryForList("""
                    SELECT k.id FROM apisix_ak_custom_binds k JOIN ravel_api_key_route_grant g
                      ON g.tenant_id=k.tenant_id AND g.api_key_id=k.id
                     WHERE g.route_id=? AND g.status='ACTIVE' AND g.del_flag='0' ORDER BY k.id FOR UPDATE OF k
                    """, Long.class, route);
        }
        String affected = event.revokeGrants() ? """
                WITH revoked AS (
                    UPDATE ravel_api_key_route_grant SET status='REVOKED',del_flag='1',revoked_at=now()
                     WHERE route_id=? AND status='ACTIVE' AND del_flag='0' RETURNING tenant_id,api_key_id)
                UPDATE apisix_ak_custom_binds k SET grant_version=k.grant_version+1,update_time=now()
                  FROM revoked g WHERE k.id=g.api_key_id AND k.tenant_id=g.tenant_id AND k.del_flag='0'
                RETURNING k.id,k.tenant_id,greatest(k.version,k.grant_version) AS desired
                """ : """
                SELECT k.id,k.tenant_id,greatest(k.version,k.grant_version) AS desired
                  FROM apisix_ak_custom_binds k JOIN ravel_api_key_route_grant g
                    ON g.tenant_id=k.tenant_id AND g.api_key_id=k.id
                 WHERE g.route_id=? AND g.status='ACTIVE' AND g.del_flag='0' AND k.del_flag='0'
                """;
        var requests = sql.<ApiKeyDomainEvent>query(affected, (row, i) -> new ApiKeyGatewaySyncRequested(
                row.getString("id"), row.getString("tenant_id"), row.getLong("desired"), "ApiRoute" + event.status(),
                event.occurredAt()), route);
        keys.append(requests, actor);
    }
}
