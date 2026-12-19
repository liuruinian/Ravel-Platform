package com.ravel.system.infrastructure.event;

import com.ravel.system.application.event.port.OutboxEventTransport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxRelayTest {
    @Mock
    OutboxEventMapper mapper;
    @Mock
    OutboxEventTransport transport;

    @Test
    void publishesAndMarksEventPublished() {
        OutboxEventPO event = event("event-1");
        when(mapper.selectPending(100)).thenReturn(List.of(event));
        when(mapper.claim("event-1")).thenReturn(1);
        OutboxRelay relay = new OutboxRelay(mapper, transport, 100, 8);

        relay.relay();

        verify(transport).publish(any());
        verify(mapper).markPublished("event-1");
    }

    @Test
    void recordsRetryAndDeadLetterAfterTransportFailure() {
        OutboxEventPO event = event("event-2");
        when(mapper.selectPending(anyInt())).thenReturn(List.of(event));
        when(mapper.claim("event-2")).thenReturn(1);
        doThrow(new IllegalStateException("broker unavailable")).when(transport).publish(any());
        OutboxRelay relay = new OutboxRelay(mapper, transport, 10, 3);

        relay.relay();

        verify(mapper).markFailed("event-2", "broker unavailable", 3);
    }

    private OutboxEventPO event(String id) {
        OutboxEventPO event = new OutboxEventPO();
        event.setId(id);
        event.setTenantId("demo");
        event.setAggregateType("Tenant");
        event.setAggregateId("demo");
        event.setEventType("TenantCreated");
        event.setSchemaVersion(1);
        event.setPayload("{}");
        event.setOccurredAt(Instant.now());
        return event;
    }
}
