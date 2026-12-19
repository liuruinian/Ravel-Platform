package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeyBound(String aggregateId, String tenantId, long userId, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyBound"; }
}
