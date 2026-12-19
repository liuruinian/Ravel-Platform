package com.ravel.system.infrastructure.event;

import com.ravel.security.context.TenantContext;
import com.ravel.security.context.TenantExecutionContext;
import com.ravel.system.application.event.DeliveryFailure;
import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.application.event.port.OutboxEventTransport;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/** Claim and acknowledge with independent atomic statements. No transaction is held across remote calls. */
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
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void relay() {
        mapper.releaseExpiredClaims();
        for (var event : mapper.selectPending(batchSize, transport.pausedAggregates())) {
            String token = UUID.randomUUID().toString();
            try {
                if (mapper.claim(event.getId(), token) != 1) continue;
            } catch (DuplicateKeyException alreadyInFlight) {
                // Another replica owns this aggregate and will release its unique lease.
                continue;
            }
            var previous = TenantContext.getExecutionContext();
            try {
                TenantContext.setExecutionContext(event.getTenantId() == null ? null
                        : new TenantExecutionContext(event.getTenantId(), "outbox", false, false, "outbox"));
                transport.publish(new OutboxMessage(event.getId(), event.getTenantId(), event.getAggregateType(),
                        event.getAggregateId(), event.getEventType(), event.getSchemaVersion(), event.getPayload(),
                        event.getOccurredAt(), token));
                mapper.markPublished(event.getId(), token);
            } catch (RuntimeException error) {
                boolean terminal = error instanceof DeliveryFailure failure && !failure.retryable();
                String code = error instanceof DeliveryFailure ? error.getMessage() : error.getClass().getSimpleName();
                mapper.markFailed(event.getId(), token, code, terminal ? 1 : maxAttempts);
            } finally {
                TenantContext.setExecutionContext(previous);
            }
        }
    }
}
