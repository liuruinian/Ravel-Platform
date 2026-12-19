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
        when(mapper.selectPending(eq(100), eq(java.util.Set.of()))).thenReturn(List.of(event));
        when(mapper.claim(eq("event-1"), anyString())).thenReturn(1);
        OutboxRelay relay = new OutboxRelay(mapper, transport, 100, 8);

        relay.relay();

        verify(transport).publish(any());
        verify(mapper).markPublished(eq("event-1"), anyString());
    }

    @Test
    void recordsRetryAndDeadLetterAfterTransportFailure() {
        OutboxEventPO event = event("event-2");
        when(mapper.selectPending(anyInt(), eq(java.util.Set.of()))).thenReturn(List.of(event));
        when(mapper.claim(eq("event-2"), anyString())).thenReturn(1);
        doThrow(new IllegalStateException("broker unavailable")).when(transport).publish(any());
        OutboxRelay relay = new OutboxRelay(mapper, transport, 10, 3);

        relay.relay();

        verify(mapper).markFailed(eq("event-2"), anyString(), eq("IllegalStateException"), eq(3));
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
