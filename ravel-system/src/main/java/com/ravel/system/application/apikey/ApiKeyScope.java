package com.ravel.system.application.apikey;

import com.ravel.security.context.TenantContext;
import com.ravel.system.domain.apikey.model.ApiKeyViolation;

/** TenantFilter resolves cross-tenant headers only for platform administrators. */
public final class ApiKeyScope {
    private ApiKeyScope() { }

    public static String require(String requestedTenant) {
        String selected = TenantContext.requireTenantId();
        if (!selected.equals(requestedTenant)) {
            throw new ApiKeyViolation("TENANT_ACCESS_DENIED", "The selected tenant does not match this operation");
        }
        return selected;
    }
}
