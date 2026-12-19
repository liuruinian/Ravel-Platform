package com.ravel.system.domain.subscription;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Subscription aggregate. Quota consumption is guarded here so callers cannot
 * silently exceed the plan when concurrent commands arrive.
 */
public final class Subscription {
    private final String id;
    private final String tenantId;
    private final String packageId;
    private final EffectivePeriod period;
    private final Map<String, Long> quotaLimits;
    private final Map<String, Long> quotaUsage;
    private SubscriptionStatus status;
    private long version;

    private Subscription(String id, String tenantId, String packageId,
                         EffectivePeriod period, Map<String, Long> quotaLimits,
                         Map<String, Long> quotaUsage, SubscriptionStatus status,
                         long version) {
        this.id = Objects.requireNonNull(id, "id");
        this.tenantId = Objects.requireNonNull(tenantId, "tenantId");
        this.packageId = Objects.requireNonNull(packageId, "packageId");
        this.period = Objects.requireNonNull(period, "period");
        this.quotaLimits = new HashMap<>(quotaLimits);
        this.quotaUsage = new HashMap<>(quotaUsage);
        this.status = Objects.requireNonNull(status, "status");
        this.version = version;
    }

    public static Subscription activate(String id, String tenantId, String packageId,
                                        EffectivePeriod period, Map<String, Long> quotaLimits) {
        return new Subscription(id, tenantId, packageId, period, quotaLimits,
                Map.of(), SubscriptionStatus.ACTIVE, 0);
    }

    public static Subscription reconstitute(String id, String tenantId, String packageId,
                                            EffectivePeriod period, Map<String, Long> quotaLimits,
                                            Map<String, Long> quotaUsage,
                                            SubscriptionStatus status, long version) {
        return new Subscription(id, tenantId, packageId, period, quotaLimits,
                quotaUsage, status, version);
    }

    public void refreshStatus(Instant now) {
        if (status == SubscriptionStatus.CANCELLED || status == SubscriptionStatus.SUSPENDED) {
            return;
        }
        if (period.isActiveAt(now)) {
            status = SubscriptionStatus.ACTIVE;
        } else if (period.isInGracePeriodAt(now)) {
            status = SubscriptionStatus.GRACE_PERIOD;
        } else {
            status = SubscriptionStatus.EXPIRED;
        }
    }

    /**
     * Grace period is read-only. Authentication, tenant administration and new
     * resource creation are blocked while billing and export operations remain
     * available for recovery.
     */
    public boolean allows(String capability, Instant now) {
        refreshStatus(now);
        if (status == SubscriptionStatus.ACTIVE) {
            return true;
        }
        return status == SubscriptionStatus.GRACE_PERIOD
                && ("BILLING_READ".equals(capability)
                || "DATA_EXPORT".equals(capability)
                || "SUPPORT_READ".equals(capability));
    }

    public void consumeQuota(String quotaCode, long amount, Instant now) {
        Objects.requireNonNull(quotaCode, "quotaCode");
        if (amount <= 0) {
            throw new IllegalArgumentException("Quota amount must be positive");
        }
        refreshStatus(now);
        if (status != SubscriptionStatus.ACTIVE) {
            throw new IllegalStateException("Subscription is not active for quota consumption");
        }
        long limit = quotaLimits.getOrDefault(quotaCode, 0L);
        long used = quotaUsage.getOrDefault(quotaCode, 0L);
        if (used > limit - amount) {
            throw new IllegalStateException("Quota exceeded for " + quotaCode);
        }
        quotaUsage.put(quotaCode, used + amount);
        version++;
    }

    public void downgrade(Map<String, Long> newLimits, Instant now) {
        refreshStatus(now);
        newLimits.forEach((code, limit) -> {
            long used = quotaUsage.getOrDefault(code, 0L);
            if (limit < used) {
                throw new IllegalStateException("Downgrade requires remediation for quota " + code);
            }
        });
        quotaLimits.clear();
        quotaLimits.putAll(newLimits);
        version++;
    }

    public String id() {
        return id;
    }

    public String tenantId() {
        return tenantId;
    }

    public String packageId() {
        return packageId;
    }

    public EffectivePeriod period() {
        return period;
    }

    public SubscriptionStatus status() {
        return status;
    }

    public long version() {
        return version;
    }

    public Map<String, Long> quotaLimits() {
        return Map.copyOf(quotaLimits);
    }

    public Map<String, Long> quotaUsage() {
        return Map.copyOf(quotaUsage);
    }
}
