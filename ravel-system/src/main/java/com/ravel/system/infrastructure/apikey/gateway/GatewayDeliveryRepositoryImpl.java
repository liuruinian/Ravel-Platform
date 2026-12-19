package com.ravel.system.infrastructure.apikey.gateway;

import com.ravel.system.domain.apikey.event.GatewayDeliveryRescheduled;
import com.ravel.system.domain.apikey.model.ApiKeyViolation;
import com.ravel.system.domain.apikey.model.GatewayDelivery;
import com.ravel.system.domain.apikey.port.GatewayDeliveryRepository;
import com.ravel.system.infrastructure.apikey.event.GatewayAudit;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.UUID;

@Repository
public class GatewayDeliveryRepositoryImpl implements GatewayDeliveryRepository {
    private final JdbcTemplate sql;
    private final GatewayAudit audit;

    public GatewayDeliveryRepositoryImpl(JdbcTemplate sql, GatewayAudit audit) {
        this.sql = sql;
        this.audit = audit;
    }

    @Override public GatewayDelivery lock(UUID attempt) {
        return sql.query("""
                SELECT e.id,e.tenant_id,a.target_code,a.status,e.status AS event_status
                FROM ravel_outbox_event e JOIN ravel_api_gateway_sync_attempt a ON a.outbox_event_id=e.id
                WHERE a.id=? AND e.aggregate_type IN ('ApiKey','ApiRoute') FOR UPDATE OF e
                """, (row, index) -> GatewayDelivery.restore(attempt, row.getString("id"), row.getString("tenant_id"),
                row.getString("target_code"), row.getString("status"), row.getString("event_status")), attempt)
                .stream().findFirst().orElseThrow(() -> new ApiKeyViolation("GATEWAY_SYNC_NOT_FOUND", "Delivery not found"));
    }

    @Override public void save(GatewayDeliveryRescheduled change) {
        if (sql.update("""
                UPDATE ravel_outbox_event SET status='NEW', retry_count=0, next_retry_at=NULL, last_error=NULL
                 WHERE id=? AND status=?
                """, change.eventId(), change.previousStatus()) != 1) {
            throw new ApiKeyViolation("GATEWAY_SYNC_CONFLICT", "Delivery state changed");
        }
        sql.update("""
                UPDATE ravel_api_gateway_sync_attempt SET status='PENDING',next_retry_at=NULL,updated_at=now()
                 WHERE outbox_event_id=? AND status=?
                """, change.eventId(), change.previousStatus());
        audit.append(change.tenantId(), change.operator(), "DEAD".equals(change.previousStatus())
                ? "GatewayDeadLetterReplayed" : "GatewayRetryRequested", "GatewayDelivery", change.eventId(),
                change.targetCode(), "PENDING", null);
    }
}
