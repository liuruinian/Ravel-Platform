package com.ravel.system.application.event;

import java.time.Instant;

/**
 * Transport-neutral event envelope emitted after a local transaction commits its outbox row.
 */
public record OutboxMessage(String id, String tenantId, String aggregateType, String aggregateId,
                            String eventType, int schemaVersion, String payload, Instant occurredAt,
                            String claimToken) {
    public OutboxMessage(String id, String tenantId, String aggregateType, String aggregateId,
                         String eventType, int schemaVersion, String payload, Instant occurredAt) {
        this(id, tenantId, aggregateType, aggregateId, eventType, schemaVersion, payload, occurredAt, null);
    }
}
