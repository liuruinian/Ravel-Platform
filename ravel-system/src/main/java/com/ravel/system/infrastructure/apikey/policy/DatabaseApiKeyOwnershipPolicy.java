package com.ravel.system.infrastructure.apikey.policy;

import com.ravel.system.domain.apikey.model.OwnershipDecision;
import com.ravel.system.domain.apikey.model.UserBinding;
import com.ravel.system.domain.apikey.port.ApiKeyOwnershipPolicy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class DatabaseApiKeyOwnershipPolicy implements ApiKeyOwnershipPolicy {
    private final JdbcTemplate sql;

    public DatabaseApiKeyOwnershipPolicy(JdbcTemplate sql) { this.sql = sql; }

    @Override public OwnershipDecision evaluate(String tenantId, UserBinding requested) {
        // Pin the validated user until the binding and its event commit.
        var matches = sql.queryForList("""
                SELECT u.id FROM ravel_user u JOIN ravel_tenant t ON t.id=u.tenant_id
                  JOIN ravel_tenant_package s ON s.tenant_id=t.id JOIN ravel_product_package p ON p.id=s.package_id
                 WHERE u.id=? AND u.tenant_id=? AND u.deleted_at IS NULL AND u.status='ACTIVE'
                   AND t.status='ACTIVE' AND t.deleted_at IS NULL AND s.deleted_at IS NULL AND s.status='ACTIVE'
                   AND p.status='ACTIVE' AND s.starts_at <= CURRENT_TIMESTAMP
                   AND (s.expires_at IS NULL OR s.expires_at > CURRENT_TIMESTAMP) FOR SHARE OF u,t,s,p
                """, Long.class, requested.userId(), tenantId);
        return matches.isEmpty() ? OwnershipDecision.deny("User, tenant or subscription is inactive") : OwnershipDecision.allow();
    }
}
