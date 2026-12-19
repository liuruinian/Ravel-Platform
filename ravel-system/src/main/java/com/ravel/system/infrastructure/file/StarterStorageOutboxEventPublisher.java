package com.ravel.system.infrastructure.file;

import com.ravel.storage.application.StorageOutboxEvent;
import com.ravel.storage.port.StorageOutboxEventPublisher;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import org.springframework.stereotype.Component;

/** Writes the outbox row in the caller's transaction. Relay publishes after commit. */
@Component
public class StarterStorageOutboxEventPublisher implements StorageOutboxEventPublisher {
    private final OutboxEventMapper outbox;

    public StarterStorageOutboxEventPublisher(OutboxEventMapper outbox) {
        this.outbox = outbox;
    }

    @Override
    public void publish(StorageOutboxEvent event) {
        outbox.insertEvent(event.eventId(), event.tenantId(), event.aggregateType(), event.aggregateId(),
                event.eventType(), 1, event.payload(), "NEW", 0, event.occurredAt());
    }
}
