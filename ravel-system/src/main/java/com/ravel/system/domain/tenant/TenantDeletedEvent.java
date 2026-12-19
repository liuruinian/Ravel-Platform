package com.ravel.system.domain.tenant;

import java.time.Instant;

public record TenantDeletedEvent(String tenantId, Instant occurredAt, Instant purgeAfter) implements TenantDomainEvent {
    @Override
    public String eventType() {
        return "TenantDeleted";
    }
}
