package com.ravel.system.domain.apikey.model;

/** The grant decision is independent from propagation progress. */
public record ApiKeyAccess(boolean tenantActive, boolean subscriptionActive, boolean userActive) {
    public String reason(boolean deleted, boolean enabled, boolean bound, long authorizedRoutes) {
        if (deleted) return "DELETED";
        if (!tenantActive) return "TENANT_INACTIVE";
        if (!subscriptionActive) return "SUBSCRIPTION_INACTIVE";
        if (!enabled) return "DISABLED";
        if (!bound) return "UNBOUND";
        if (!userActive) return "USER_INACTIVE";
        return authorizedRoutes == 0 ? "NO_GRANTS" : "AUTHORIZED";
    }

    /** A bound credential may exist with zero grants. The gateway denies every route in that case. */
    public boolean allowsConsumer(boolean deleted, boolean enabled, boolean bound) {
        return !deleted && enabled && bound && tenantActive && subscriptionActive && userActive;
    }

    public void requireSubscription() {
        if (!tenantActive || !subscriptionActive) {
            throw new ApiKeyViolation("API_KEY_TENANT_INACTIVE", "An active tenant and subscription are required");
        }
    }
}
