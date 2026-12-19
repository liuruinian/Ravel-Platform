package com.ravel.system.domain.tenant;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Tenant aggregate root. Invariants and state transitions live in the domain
 * instead of being scattered across controllers and persistence code.
 */
public final class Tenant {
    private final TenantId id;
    private final Instant createdAt;
    private final List<TenantDomainEvent> domainEvents = new ArrayList<>();
    private String name;
    private TenantStatus status;
    private TenantIsolationMode isolationMode;
    private Instant deletedAt;
    private Instant purgeAfter;

    private Tenant(TenantId id, String name, TenantStatus status, TenantIsolationMode isolationMode,
                   Instant createdAt, Instant deletedAt, Instant purgeAfter) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = validateName(name);
        this.status = Objects.requireNonNull(status, "status");
        this.isolationMode = Objects.requireNonNull(isolationMode, "isolationMode");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.deletedAt = deletedAt;
        this.purgeAfter = purgeAfter;
    }

    public static Tenant create(TenantId id, String name, Instant now) {
        return create(id, name, TenantIsolationMode.SHARED_SCHEMA, now);
    }

    public static Tenant create(TenantId id, String name, TenantIsolationMode isolationMode, Instant now) {
        Tenant tenant = new Tenant(id, name, TenantStatus.ACTIVE, isolationMode, now, null, null);
        tenant.domainEvents.add(new TenantCreatedEvent(id.value(), now));
        return tenant;
    }

    public static Tenant reconstitute(TenantId id, String name, TenantStatus status,
                                      TenantIsolationMode isolationMode, Instant createdAt,
                                      Instant deletedAt, Instant purgeAfter) {
        return new Tenant(id, name, status, isolationMode, createdAt, deletedAt, purgeAfter);
    }

    private static String validateName(String value) {
        Objects.requireNonNull(value, "name");
        String normalized = value.trim();
        if (normalized.isEmpty() || normalized.length() > 128) {
            throw new IllegalArgumentException("Tenant name must contain 1 to 128 characters");
        }
        return normalized;
    }

    public void rename(String newName) {
        this.name = validateName(newName);
    }

    public void suspend() {
        suspend(Instant.now());
    }

    public void suspend(Instant now) {
        Objects.requireNonNull(now, "now");
        ensureNotDeleted();
        if (status == TenantStatus.SUSPENDED) {
            return;
        }
        status = TenantStatus.SUSPENDED;
        domainEvents.add(new TenantSuspendedEvent(id.value(), now));
    }

    public void activate() {
        activate(Instant.now());
    }

    public void activate(Instant now) {
        Objects.requireNonNull(now, "now");
        ensureNotDeleted();
        if (status == TenantStatus.ACTIVE) {
            return;
        }
        status = TenantStatus.ACTIVE;
        domainEvents.add(new TenantActivatedEvent(id.value(), now));
    }

    public void softDelete(Instant now, TenantDeletionPolicy policy) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(policy, "policy");
        if (status == TenantStatus.DELETED) {
            return;
        }
        status = TenantStatus.DELETED;
        deletedAt = now;
        purgeAfter = now.plus(policy.retention());
        domainEvents.add(new TenantDeletedEvent(id.value(), now, purgeAfter));
    }

    /**
     * Isolation mode is immutable after provisioning. A migration workflow
     * creates a new tenant record or changes routing metadata after cutover.
     */
    public void ensureIsolationMode(TenantIsolationMode requested) {
        if (requested != isolationMode) {
            throw new IllegalStateException("Tenant isolation mode cannot be changed online");
        }
    }

    private void ensureNotDeleted() {
        if (status == TenantStatus.DELETED) {
            throw new IllegalStateException("Deleted tenant cannot change lifecycle state");
        }
    }

    public boolean isActive() {
        return status == TenantStatus.ACTIVE;
    }

    public boolean allowsReadAndLogin() {
        return status == TenantStatus.ACTIVE;
    }

    public TenantId id() {
        return id;
    }

    public String name() {
        return name;
    }

    public TenantStatus status() {
        return status;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public TenantIsolationMode isolationMode() {
        return isolationMode;
    }

    public Instant deletedAt() {
        return deletedAt;
    }

    public Instant purgeAfter() {
        return purgeAfter;
    }

    public List<TenantDomainEvent> pullDomainEvents() {
        List<TenantDomainEvent> events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }
}
