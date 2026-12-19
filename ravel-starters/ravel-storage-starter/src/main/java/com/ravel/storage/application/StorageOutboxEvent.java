package com.ravel.storage.application;

import java.time.Instant;

public record StorageOutboxEvent(String eventId, String tenantId, String aggregateType, String aggregateId,
                                 String eventType, String payload, Instant occurredAt) { }
