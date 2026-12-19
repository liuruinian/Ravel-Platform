package com.ravel.system.infrastructure.apikey.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Append only. Errors must be classification codes, never remote response bodies. */
@Component
public class GatewayAudit {
    private final JdbcTemplate sql;
    private final int retentionDays;

    public GatewayAudit(JdbcTemplate sql, @Value("${ravel.apisix.api-key.audit-retention-days:365}") int days) {
        this.sql = sql;
        if (days <= 0) throw new IllegalArgumentException("Audit retention must be positive");
        this.retentionDays = days;
    }

    public void append(String tenantId, String actor, String action, String type, String id,
                       String target, String result, String error) {
        sql.update("""
                INSERT INTO ravel_audit_event(tenant_id,operator_id,operator_name,action_code,resource_type,
                                              resource_id,target_code,result,error_summary)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, tenantId, actor, actor, action, type, id, target, result, error);
    }

    @Scheduled(cron = "${ravel.apisix.api-key.audit-purge-cron:0 30 2 * * *}")
    public void purgeExpired() {
        sql.update("DELETE FROM ravel_audit_event WHERE occurred_at < CURRENT_TIMESTAMP - (? * INTERVAL '1 day')", retentionDays);
    }
}
