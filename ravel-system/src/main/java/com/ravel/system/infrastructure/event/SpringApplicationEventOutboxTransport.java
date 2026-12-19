package com.ravel.system.infrastructure.event;

import com.ravel.system.application.event.OutboxMessage;
import com.ravel.system.application.event.port.OutboxEventTransport;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Default transport for one service. Replace this bean with a broker adapter in production.
 */
@Component
public class SpringApplicationEventOutboxTransport implements OutboxEventTransport {
    private final ApplicationEventPublisher publisher;

    public SpringApplicationEventOutboxTransport(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Override
    public void publish(OutboxMessage message) {
        publisher.publishEvent(message);
    }
}
