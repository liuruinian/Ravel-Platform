package com.ravel.system.infrastructure.event;

import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.application.event.port.OutboxEventTransport;
import com.ravel.system.application.event.port.OutboxProjection;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Acknowledge each registered projection before publishing the local notification. */
@Component
public class SpringApplicationEventOutboxTransport implements OutboxEventTransport {
    private final ApplicationEventPublisher publisher;
    private final List<OutboxProjection> projections;

    public SpringApplicationEventOutboxTransport(ApplicationEventPublisher publisher, List<OutboxProjection> projections) {
        this.publisher = publisher;
        this.projections = List.copyOf(projections);
    }

    @Override public Set<String> pausedAggregates() {
        return projections.stream().filter(p -> !p.enabled()).flatMap(p -> p.aggregateTypes().stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override public void publish(OutboxMessage message) {
        for (var projection : projections) {
            if (projection.aggregateTypes().contains(message.aggregateType())) projection.reconcile(message);
        }
        publisher.publishEvent(message);
    }
}
