package com.ravel.system.application.tenant;

import com.ravel.system.domain.tenant.Tenant;

import java.time.Instant;

/**
 * Read model returned by both command and query use cases.
 */
public record TenantView(String id, String name, String status, String isolationMode,
                         Instant createdAt, Instant deletedAt, Instant purgeAfter) {
    public static TenantView from(Tenant tenant) {
        return new TenantView(tenant.id().value(), tenant.name(), tenant.status().name(),
                tenant.isolationMode().name(), tenant.createdAt(), tenant.deletedAt(), tenant.purgeAfter());
    }
}
