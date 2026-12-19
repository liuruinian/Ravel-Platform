package com.ravel.system.domain.tenant;

import java.time.Instant;

public record TenantSuspendedEvent(String tenantId, Instant occurredAt) implements TenantDomainEvent {
    @Override
    public String eventType() {
        return "TenantSuspended";
    }
}
