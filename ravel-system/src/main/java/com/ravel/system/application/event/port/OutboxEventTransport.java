package com.ravel.system.application.event.port;

import com.ravel.system.application.event.OutboxMessage;

/**
 * Anti-corruption port for Kafka, RocketMQ, or a local application event bus.
 */
public interface OutboxEventTransport {
    void publish(OutboxMessage message);
}
