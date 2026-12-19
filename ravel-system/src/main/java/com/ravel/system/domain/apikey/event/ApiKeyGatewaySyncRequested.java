package com.ravel.system.domain.apikey.event;

import java.time.Instant;

/** Invalidation only. The gateway worker reads the current state, never a snapshot of a secret. */
public record ApiKeyGatewaySyncRequested(String aggregateId, String tenantId, long desiredVersion,
                                         String reason, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyGatewaySyncRequested"; }
}
