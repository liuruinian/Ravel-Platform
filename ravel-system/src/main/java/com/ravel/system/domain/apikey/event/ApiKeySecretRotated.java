package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public record ApiKeySecretRotated(String aggregateId, String tenantId, long version, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeySecretRotated"; }
}
