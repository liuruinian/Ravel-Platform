package com.ravel.system.infrastructure.event;

import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.application.event.port.OutboxEventTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Polls the transactional outbox and records retry/dead-letter state transitions.
 */
@Component
public class OutboxRelay {
    private final OutboxEventMapper mapper;
    private final OutboxEventTransport transport;
    private final int batchSize;
    private final int maxAttempts;

    public OutboxRelay(OutboxEventMapper mapper, OutboxEventTransport transport,
                       @Value("${ravel.outbox.batch-size:100}") int batchSize,
                       @Value("${ravel.outbox.max-attempts:8}") int maxAttempts) {
        this.mapper = mapper;
        this.transport = transport;
        this.batchSize = Math.max(1, batchSize);
        this.maxAttempts = Math.max(1, maxAttempts);
    }

    @Scheduled(fixedDelayString = "${ravel.outbox.poll-delay-ms:5000}")
    @Transactional
    public void relay() {
        List<OutboxEventPO> pending = mapper.selectPending(batchSize);
        for (OutboxEventPO event : pending) {
            if (mapper.claim(event.getId()) != 1) {
                continue;
            }
            try {
                transport.publish(new OutboxMessage(event.getId(), event.getTenantId(), event.getAggregateType(),
                        event.getAggregateId(), event.getEventType(), event.getSchemaVersion(), event.getPayload(),
                        event.getOccurredAt()));
                mapper.markPublished(event.getId());
            } catch (RuntimeException exception) {
                mapper.markFailed(event.getId(), safeMessage(exception), maxAttempts);
            }
        }
    }

    private String safeMessage(RuntimeException exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            return exception.getClass().getName();
        }
        return message.length() > 4000 ? message.substring(0, 4000) : message;
    }
}
