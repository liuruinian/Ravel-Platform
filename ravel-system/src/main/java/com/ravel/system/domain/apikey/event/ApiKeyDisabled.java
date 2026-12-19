package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeyDisabled(String aggregateId, String tenantId, String reason, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyDisabled"; }
}
