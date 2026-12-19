package com.ravel.system.domain.tenant;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class TenantLifecycleTest {

    @Test
    void softDeleteSchedulesPurgeAfterThirtyDays() {
        Instant now = Instant.parse("2026-12-19T00:00:00Z");
        Tenant tenant = Tenant.create(new TenantId("acme"), "Acme", now);

        tenant.softDelete(now, TenantDeletionPolicy.defaultPolicy());

        assertEquals(TenantStatus.DELETED, tenant.status());
        assertEquals(now, tenant.deletedAt());
        assertEquals(Instant.parse("2027-01-18T00:00:00Z"), tenant.purgeAfter());
        assertFalse(tenant.allowsReadAndLogin());
    }

    @Test
    void isolationModeCannotChangeOnline() {
        Tenant tenant = Tenant.create(new TenantId("acme"), "Acme",
                TenantIsolationMode.SHARED_SCHEMA, Instant.now());

        assertThrows(IllegalStateException.class,
                () -> tenant.ensureIsolationMode(TenantIsolationMode.DEDICATED_DATABASE));
    }

    @Test
    void activateUsesProvidedClockAndRecordsEvent() {
        Instant now = Instant.parse("2026-12-19T01:00:00Z");
        Tenant tenant = Tenant.reconstitute(new TenantId("acme"), "Acme", TenantStatus.SUSPENDED,
                TenantIsolationMode.SHARED_SCHEMA, now.minusSeconds(60), null, null);

        tenant.activate(now);

        assertEquals(TenantStatus.ACTIVE, tenant.status());
        TenantDomainEvent event = tenant.pullDomainEvents().getFirst();
        assertInstanceOf(TenantActivatedEvent.class, event);
        assertEquals(now, event.occurredAt());
    }
}
