package com.ravel.system.domain.tenant;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TenantTest {
    @Test
    void aggregateOwnsLifecycleTransitions() {
        Tenant tenant = Tenant.create(new TenantId("acme"), "Acme", Instant.parse("2026-01-01T00:00:00Z"));

        assertThat(tenant.isActive()).isTrue();
        tenant.suspend();
        assertThat(tenant.status()).isEqualTo(TenantStatus.SUSPENDED);
        tenant.activate();
        assertThat(tenant.isActive()).isTrue();
    }

    @Test
    void valueObjectsRejectUnsafeIdentifiers() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> new TenantId("../cross-tenant"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
