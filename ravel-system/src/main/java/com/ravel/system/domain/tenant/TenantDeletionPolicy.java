package com.ravel.system.domain.tenant;

import java.time.Duration;
import java.util.Objects;

/**
 * Retention policy for a soft-deleted tenant.
 */
public record TenantDeletionPolicy(Duration retention) {
    public TenantDeletionPolicy {
        Objects.requireNonNull(retention, "retention");
        if (retention.isNegative() || retention.isZero()) {
            throw new IllegalArgumentException("Tenant retention must be positive");
        }
    }

    public static TenantDeletionPolicy defaultPolicy() {
        return new TenantDeletionPolicy(Duration.ofDays(30));
    }
}
