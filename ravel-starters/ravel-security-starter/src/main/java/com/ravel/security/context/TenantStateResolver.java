package com.ravel.security.context;

/**
 * Optional service-level port used by the security filter to reject suspended
 * or soft-deleted tenants before a controller or query executes.
 */
@FunctionalInterface
public interface TenantStateResolver {
    boolean isAvailable(String tenantId);
}
