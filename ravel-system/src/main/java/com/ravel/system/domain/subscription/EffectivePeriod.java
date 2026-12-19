package com.ravel.system.domain.subscription;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record EffectivePeriod(Instant startsAt, Instant expiresAt, Duration gracePeriod) {
    public EffectivePeriod {
        Objects.requireNonNull(startsAt, "startsAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        Objects.requireNonNull(gracePeriod, "gracePeriod");
        if (!startsAt.isBefore(expiresAt)) {
            throw new IllegalArgumentException("Subscription start must be before expiry");
        }
        if (gracePeriod.isNegative()) {
            throw new IllegalArgumentException("Grace period cannot be negative");
        }
    }

    public Instant graceUntil() {
        return expiresAt.plus(gracePeriod);
    }

    public boolean isActiveAt(Instant now) {
        return !now.isBefore(startsAt) && now.isBefore(expiresAt);
    }

    public boolean isInGracePeriodAt(Instant now) {
        return !now.isBefore(expiresAt) && now.isBefore(graceUntil());
    }
}
