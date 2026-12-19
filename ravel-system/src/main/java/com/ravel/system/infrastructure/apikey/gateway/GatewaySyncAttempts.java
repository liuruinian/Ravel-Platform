package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.apisix.config.ApisixTargets;
import com.ravel.system.domain.apikey.event.ApiKeyGatewaySyncDeadLettered;
import com.ravel.system.domain.apikey.event.ApiKeyGatewaySyncFailed;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import com.ravel.system.application.event.DeliveryFailure;
import java.util.UUID;
import java.time.Clock;
import tools.jackson.databind.json.JsonMapper;
import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.infrastructure.apikey.event.GatewayAudit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Short transactions around one target. An HTTP request is never part of either transaction. */
@Repository
public class GatewaySyncAttempts {
    private final JdbcTemplate sql;
    private final GatewayAudit audit;
    private final int maxAttempts;
    private final ApisixTargets targets;
    private final Clock clock;
    private final OutboxEventMapper outbox;
    private final JsonMapper json = new JsonMapper();

    public GatewaySyncAttempts(JdbcTemplate sql, GatewayAudit audit, ApisixTargets targets,
                               OutboxEventMapper outbox, Clock clock, @Value("${ravel.outbox.max-attempts:8}") int maxAttempts) {
        this.sql = sql;
        this.targets = targets;
        this.clock = clock;
        this.outbox = outbox;
        this.audit = audit;
        this.maxAttempts = Math.max(maxAttempts, 1);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void initialize(String eventId, String type, String resourceId, long version) {
        for (var target : targets.clients()) {
            sql.update("""
                    INSERT INTO ravel_api_gateway_sync_attempt
                        (outbox_event_id,target_code,resource_type,resource_id,desired_version)
                    VALUES (?,?,?,?,?) ON CONFLICT DO NOTHING
                    """, eventId, target.targetCode(), type, resourceId, version);
        }
    }

    /** Preserve the target snapshot when the read view itself is temporarily unavailable. */
    public long recordedVersion(OutboxMessage event) {
        return sql.queryForObject("""
                SELECT coalesce(max(desired_version), 0) FROM ravel_api_gateway_sync_attempt
                 WHERE outbox_event_id=? AND resource_type=? AND resource_id=?
                """, Long.class, event.id(), event.aggregateType(), event.aggregateId());
    }

    @Transactional
    public boolean begin(OutboxMessage event, String target, long version) {
        extendLease(event);
        return sql.update("""
                INSERT INTO ravel_api_gateway_sync_attempt AS a
                    (outbox_event_id,target_code,resource_type,resource_id,desired_version,status,attempt_count)
                VALUES (?,?,?,?,?,'RUNNING',1)
                ON CONFLICT (outbox_event_id,target_code,resource_type,resource_id) DO UPDATE
                   SET status='RUNNING', attempt_count=a.attempt_count+1, desired_version=excluded.desired_version,
                       updated_at=CURRENT_TIMESTAMP, next_retry_at=NULL, completed_at=NULL
                 WHERE a.status NOT IN ('SUCCEEDED','DEAD') OR a.desired_version<>excluded.desired_version
                """, event.id(), target, event.aggregateType(), event.aggregateId(), version) == 1;
    }

    @Transactional
    public void finish(OutboxMessage event, String target, String error, boolean retryable) {
        extendLease(event);
        var status = sql.queryForObject("""
                UPDATE ravel_api_gateway_sync_attempt a SET
                    status=CASE WHEN ? THEN 'SUCCEEDED' WHEN ? AND e.retry_count+1<? THEN 'FAILED' ELSE 'DEAD' END,
                    completed_at=CASE WHEN ? THEN CURRENT_TIMESTAMP ELSE NULL END,
                    last_error=?, updated_at=CURRENT_TIMESTAMP,
                    next_retry_at=CASE WHEN ? AND e.retry_count+1<? THEN
                         CURRENT_TIMESTAMP+(POWER(2,LEAST(e.retry_count,8))*INTERVAL '5 seconds') ELSE NULL END
                FROM ravel_outbox_event e WHERE e.id=a.outbox_event_id AND a.outbox_event_id=? AND a.target_code=?
                RETURNING a.status
                """, String.class, error == null, retryable, maxAttempts, error == null, error, error != null && retryable,
                maxAttempts, event.id(), target);
        audit.append(event.tenantId(), "outbox", "GatewaySync" + status, event.aggregateType(),
                event.aggregateId(), target, error == null ? "SUCCESS" : "FAILURE", error);
        if (error != null && "ApiKey".equals(event.aggregateType())) {
            Object notification = "DEAD".equals(status)
                    ? new ApiKeyGatewaySyncDeadLettered(event.id(), event.aggregateId(), target, error)
                    : new ApiKeyGatewaySyncFailed(event.id(), event.aggregateId(), target, error);
            // A separate aggregate type prevents recursive projection of a failure notification.
            outbox.insertEvent(UUID.randomUUID().toString(), event.tenantId(), "GatewayDelivery", event.id(),
                    notification.getClass().getSimpleName(), 1, json.writeValueAsString(notification),
                    "NEW", 0, clock.instant());
        }
    }

    public void verifyCompletion(OutboxMessage event) {
        var pending = sql.query("""
                SELECT status, last_error FROM ravel_api_gateway_sync_attempt
                WHERE outbox_event_id=? AND status<>'SUCCEEDED'
                ORDER BY CASE WHEN status='FAILED' THEN 0 ELSE 1 END LIMIT 1
                """, (rs, i) -> new DeliveryFailure(rs.getString("last_error"), "FAILED".equals(rs.getString("status"))),
                event.id());
        if (!pending.isEmpty()) throw pending.getFirst();
    }

    /** A removed target must never make a pending event appear delivered. */
    public java.util.List<String> missingTargets(OutboxMessage event) {
        var enabled = targets.clients().stream().map(client -> client.targetCode()).toList();
        return sql.queryForList("""
                SELECT target_code FROM ravel_api_gateway_sync_attempt WHERE outbox_event_id=?
                 AND status NOT IN ('SUCCEEDED','DEAD')
                """, String.class, event.id()).stream().filter(code -> !enabled.contains(code)).toList();
    }

    private void extendLease(OutboxMessage event) {
        if (sql.update("""
                UPDATE ravel_outbox_event SET claimed_at=CURRENT_TIMESTAMP
                 WHERE id=? AND status='PUBLISHING' AND claim_token=?
                """, event.id(), event.claimToken()) != 1) throw new DeliveryFailure("DELIVERY_LEASE_EXPIRED", true);
    }
}
