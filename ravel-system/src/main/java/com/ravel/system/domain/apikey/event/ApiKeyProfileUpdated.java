package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeyProfileUpdated(String aggregateId, String tenantId, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyProfileUpdated"; }
}
