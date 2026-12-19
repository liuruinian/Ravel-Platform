package com.ravel.system.domain.apikey.model;

import com.ravel.system.domain.apikey.event.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ApiKeyBinding {
    private final ApiKeyId id;
    private final String tenantId;
    private final AppKey appKey;
    private CustomerIdentity customer;
    private EncryptedApiSecret secret;
    private UserBinding userBinding;
    private ApiKeyLifecycleStatus status;
    private long version;
    private final List<ApiKeyDomainEvent> domainEvents = new ArrayList<>();

    private ApiKeyBinding(ApiKeyId id, String tenantId, CustomerIdentity customer, AppKey appKey,
                          EncryptedApiSecret secret, UserBinding userBinding,
                          ApiKeyLifecycleStatus status, long version) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.customer = Objects.requireNonNull(customer, "customer");
        this.appKey = Objects.requireNonNull(appKey, "appKey");
        this.secret = Objects.requireNonNull(secret, "secret");
        this.userBinding = userBinding;
        this.status = Objects.requireNonNull(status, "status");
        this.version = version;
    }

    public static ApiKeyBinding create(ApiKeyCreationData data, Instant now) {
        Objects.requireNonNull(data, "data");
        Objects.requireNonNull(now, "now");
        ApiKeyBinding binding = new ApiKeyBinding(new ApiKeyId(0), data.tenantId(), data.customer(), data.appKey(),
                data.encryptedSecret(), null, ApiKeyLifecycleStatus.ENABLED, 0);
        binding.domainEvents.add(new ApiKeyCreated("0", data.tenantId(), data.appKey().value(), now));
        return binding;
    }

    public static ApiKeyBinding reconstitute(ApiKeyId id, String tenantId, CustomerIdentity customer, AppKey appKey,
                                             EncryptedApiSecret secret, UserBinding userBinding,
                                             ApiKeyLifecycleStatus status, long version) {
        return new ApiKeyBinding(id, tenantId, customer, appKey, secret, userBinding, status, version);
    }

    public void bindToUser(UserBinding requested, OwnershipDecision decision, Instant now) {
        Objects.requireNonNull(requested, "requested");
        Objects.requireNonNull(decision, "decision");
        ensureMutable();
        if (!tenantId.equals(requested.tenantId())) throw new IllegalArgumentException("User binding tenant does not match API-Key tenant");
        if (!customer.enabled()) throw new IllegalStateException("Customer is disabled");
        if (!decision.allowed()) throw new IllegalArgumentException(decision.reason());
        userBinding = requested;
        version++;
        domainEvents.add(new ApiKeyBound(aggregateId(), tenantId, requested.userId(), now));
    }

    public void unbind(String operator, Instant now) {
        ensureMutable();
        if (userBinding == null) return;
        userBinding = null;
        version++;
        domainEvents.add(new ApiKeyUnbound(aggregateId(), tenantId, now));
    }

    public void rotateSecret(EncryptedApiSecret rotated, Instant now) {
        ensureMutable();
        this.secret = Objects.requireNonNull(rotated, "rotated");
        version++;
        domainEvents.add(new ApiKeySecretRotated(aggregateId(), tenantId, version, now));
    }

    public void disable(String reason, Instant now) {
        if (status == ApiKeyLifecycleStatus.DELETED) throw new IllegalStateException("Deleted API-Key cannot be disabled");
        if (status == ApiKeyLifecycleStatus.DISABLED) return;
        status = ApiKeyLifecycleStatus.DISABLED;
        version++;
        domainEvents.add(new ApiKeyDisabled(aggregateId(), tenantId, reason == null ? "" : reason, now));
    }

    public void enable(Instant now) {
        if (status == ApiKeyLifecycleStatus.DELETED) throw new IllegalStateException("Deleted API-Key cannot be enabled");
        if (status == ApiKeyLifecycleStatus.ENABLED) return;
        status = ApiKeyLifecycleStatus.ENABLED;
        version++;
        domainEvents.add(new ApiKeyEnabled(aggregateId(), tenantId, now));
    }

    public void softDelete(Instant now) {
        if (userBinding != null) throw new IllegalStateException("API-Key must be unbound before deletion");
        if (status == ApiKeyLifecycleStatus.DELETED) return;
        status = ApiKeyLifecycleStatus.DELETED;
        version++;
        domainEvents.add(new ApiKeyDeleted(aggregateId(), tenantId, now));
    }

    public boolean effectiveAccess(boolean tenantActive, boolean userActive) {
        return status == ApiKeyLifecycleStatus.ENABLED && userBinding != null && customer.enabled()
                && tenantActive && userActive;
    }

    private void ensureMutable() {
        if (status == ApiKeyLifecycleStatus.DELETED) throw new IllegalStateException("Deleted API-Key cannot change");
    }

    private String aggregateId() { return Long.toString(id.value()); }
    public ApiKeyId id() { return id; }
    public String tenantId() { return tenantId; }
    public AppKey appKey() { return appKey; }
    public CustomerIdentity customer() { return customer; }
    public EncryptedApiSecret secret() { return secret; }
    public UserBinding userBinding() { return userBinding; }
    public long userId() { return userBinding == null ? 0 : userBinding.userId(); }
    public boolean isBound() { return userBinding != null; }
    public ApiKeyLifecycleStatus status() { return status; }
    public long version() { return version; }
    public List<ApiKeyDomainEvent> pullDomainEvents() {
        List<ApiKeyDomainEvent> events = List.copyOf(domainEvents);
        domainEvents.clear();
        return events;
    }
}
