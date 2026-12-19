package com.ravel.system.domain.apikey.model;

import com.ravel.system.domain.apikey.event.ApiKeyRouteGrantsReplaced;
import java.time.Instant;
import java.util.List;
import java.util.Set;

/** One version for the whole selection, including an empty set. */
public final class ApiKeyRouteGrantSet {
    private final ApiKeyId owner;
    private final String tenantId;
    private final ApiKeyAccess access;
    private long version;
    private List<Long> selection;

    private ApiKeyRouteGrantSet(ApiKeyId owner, String tenantId, long version, List<Long> selection, ApiKeyAccess access) {
        this.owner = owner;
        this.tenantId = tenantId;
        this.version = version;
        this.selection = List.copyOf(selection);
        this.access = access;
    }

    public static ApiKeyRouteGrantSet restore(ApiKeyId owner, String tenantId, long version,
                                             List<Long> selection, ApiKeyAccess access) {
        return new ApiKeyRouteGrantSet(owner, tenantId, version, selection, access);
    }

    public ApiKeyRouteGrantsReplaced replaceAll(String tenant, List<Long> requested, long expectedVersion,
                                               long quota, Set<Long> activeRoutes, Instant now) {
        if (!tenantId.equals(tenant)) throw ApiKeyViolation.missing();
        if (version != expectedVersion) {
            throw new ApiKeyViolation("API_KEY_GRANT_VERSION_CONFLICT", "Grant version has changed, refresh and retry");
        }
        if (requested == null || requested.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new ApiKeyViolation("API_KEY_ROUTE_INVALID", "Route ids must be positive");
        }
        List<Long> next = requested.stream().distinct().sorted().toList();
        // Revocation remains available after a downgrade or subscription expiry.
        if (!selection.containsAll(next)) {
            access.requireSubscription();
            if (next.size() > quota) {
                throw new ApiKeyViolation("API_KEY_ROUTE_QUOTA_EXCEEDED", "API-Key route authorization quota exceeded");
            }
        }
        if (!activeRoutes.containsAll(next)) {
            throw new ApiKeyViolation("API_KEY_ROUTE_INVALID", "The selection includes an unavailable route");
        }
        selection = next;
        return new ApiKeyRouteGrantsReplaced(Long.toString(owner.value()), tenantId, next, ++version, now);
    }

    public List<Long> selection() { return selection; }
    public String tenantId() { return tenantId; }
    public long apiKeyId() { return owner.value(); }
    public long version() { return version; }
}
