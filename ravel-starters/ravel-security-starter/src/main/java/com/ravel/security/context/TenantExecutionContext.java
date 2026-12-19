package com.ravel.security.context;

import java.util.Objects;

public record TenantExecutionContext(String tenantId, String actorId, boolean platformScope,
                                     boolean tenantFilterIgnored, String source) {
    public TenantExecutionContext {
        Objects.requireNonNull(tenantId, "tenantId");
        if (tenantId.isBlank()) {
            throw new IllegalArgumentException("tenantId must not be blank");
        }
    }

    public TenantExecutionContext withTenant(String value) {
        return new TenantExecutionContext(value, actorId, platformScope, tenantFilterIgnored, source);
    }

    public TenantExecutionContext ignoreFilter() {
        return new TenantExecutionContext(tenantId, actorId, platformScope, true, source);
    }
}
