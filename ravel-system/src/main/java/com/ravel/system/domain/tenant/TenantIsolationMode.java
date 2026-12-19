package com.ravel.system.domain.tenant;

/**
 * Storage isolation mode selected when a tenant is provisioned.
 * Changing this value after provisioning requires a migration workflow.
 */
public enum TenantIsolationMode {
    SHARED_SCHEMA,
    DEDICATED_DATABASE,
    HYBRID
}
