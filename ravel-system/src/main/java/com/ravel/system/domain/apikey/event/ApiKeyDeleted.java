package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeyDeleted(String aggregateId, String tenantId, String appKey, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyDeleted"; }
}
