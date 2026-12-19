package com.ravel.system.domain.apiroute;

import com.ravel.system.domain.apiroute.event.ApiRouteReconcileRequested;
import java.time.Instant;
import java.util.Set;

/** Only a validated operation can be registered. No setter can disable HMAC or ACL. */
public final class ApiRoute {
    private final long id;
    private OpenApiOperation operation;
    private String status;
    private long version;
    private long aclRevision;

    private ApiRoute(long id, OpenApiOperation operation, String status, long version, long aclRevision) {
        if (id < 0 || version < 0 || aclRevision < 0 || aclRevision > version
                || !Set.of("ACTIVE","STALE","DISABLED").contains(status)) throw ApiRouteViolation.invalid();
        this.id = id;
        this.operation = operation;
        this.status = status;
        this.version = version;
        this.aclRevision = aclRevision;
    }

    public static ApiRoute register(OpenApiOperation operation) { return new ApiRoute(0, operation, "ACTIVE", 0, 0); }
    public static ApiRoute restore(long id, OpenApiOperation op, String status, long version) {
        return restore(id, op, status, version, 0);
    }

    public static ApiRoute restore(long id, OpenApiOperation op, String status, long version, long aclRevision) {
        return new ApiRoute(id, op, status, version, aclRevision);
    }

    public Change disable(long expected) {
        if (expected != version || !"ACTIVE".equals(status)) throw ApiRouteViolation.conflict();
        status = "DISABLED";
        version++;
        return new Change(this, true);
    }

    Change withdraw() {
        if (!active()) throw ApiRouteViolation.conflict();
        status = "STALE";
        version++;
        return new Change(this, true);
    }

    Change calibrate(OpenApiOperation desired) {
        if (!operation.routeCode().equals(desired.routeCode())) throw ApiRouteViolation.conflict();
        // A target can miss a consumer revocation. Never accept labels issued before withdrawal.
        if (!active()) aclRevision = version + 1;
        operation = desired;
        status = "ACTIVE";
        version++;
        return new Change(this, false);
    }

    public record Change(ApiRoute route, boolean revokeGrants) {
        public ApiRouteReconcileRequested event(long persistedId, Instant now) {
            return new ApiRouteReconcileRequested(Long.toString(persistedId), route.operation().routeCode(),
                    route.version(), route.status(), revokeGrants, now);
        }
    }

    public boolean active() { return "ACTIVE".equals(status); }
    public boolean authRequired() { return true; }
    public boolean aclEnabled() { return true; }
    public long id() { return id; }
    public OpenApiOperation operation() { return operation; }
    public long version() { return version; }
    public long aclRevision() { return aclRevision; }
    public String status() { return status; }
}
