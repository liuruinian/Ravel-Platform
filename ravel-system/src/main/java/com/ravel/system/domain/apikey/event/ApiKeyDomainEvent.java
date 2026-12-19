package com.ravel.system.domain.apikey.event;

import java.time.Instant;

public interface ApiKeyDomainEvent {
    String eventType();
    String aggregateId();
    Instant occurredAt();
}
