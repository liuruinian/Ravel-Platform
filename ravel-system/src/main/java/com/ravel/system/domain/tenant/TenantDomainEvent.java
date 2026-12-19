package com.ravel.system.domain.tenant;

import java.time.Instant;

public sealed interface TenantDomainEvent permits TenantCreatedEvent, TenantSuspendedEvent, TenantActivatedEvent, TenantDeletedEvent {
    String eventType();

    String tenantId();

    Instant occurredAt();
}
