package com.ravel.system.domain.subscription;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SubscriptionPolicyTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant EXPIRES = Instant.parse("2026-12-01T00:00:00Z");

    @Test
    void gracePeriodAllowsRecoveryReadsButBlocksWrites() {
        Subscription subscription = Subscription.activate(
                "sub-1", "tenant-1", "starter",
                new EffectivePeriod(START, EXPIRES, Duration.ofDays(15)),
                Map.of("users", 10L));

        Instant graceDate = Instant.parse("2026-12-05T00:00:00Z");

        assertTrue(subscription.allows("BILLING_READ", graceDate));
        assertTrue(subscription.allows("DATA_EXPORT", graceDate));
        assertFalse(subscription.allows("USER_CREATE", graceDate));
        assertEquals(SubscriptionStatus.GRACE_PERIOD, subscription.status());
    }

    @Test
    void downgradeRequiresRemediationWhenUsageExceedsNewLimit() {
        Subscription subscription = Subscription.activate(
                "sub-1", "tenant-1", "starter",
                new EffectivePeriod(START, EXPIRES, Duration.ofDays(15)),
                Map.of("users", 10L));
        subscription.consumeQuota("users", 8, Instant.parse("2026-06-01T00:00:00Z"));

        assertThrows(IllegalStateException.class,
                () -> subscription.downgrade(Map.of("users", 5L), Instant.parse("2026-06-01T00:00:00Z")));
    }
}
