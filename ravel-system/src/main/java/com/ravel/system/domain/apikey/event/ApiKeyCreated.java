package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeyCreated(String aggregateId, String tenantId, String appKey, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyCreated"; }
}
