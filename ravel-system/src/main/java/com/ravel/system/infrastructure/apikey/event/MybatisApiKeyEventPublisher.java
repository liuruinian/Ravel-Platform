package com.ravel.system.infrastructure.apikey.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.domain.apikey.event.ApiKeyDomainEvent;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
public class MybatisApiKeyEventPublisher implements ApiKeyEventPublisher {
    private final OutboxEventMapper outbox;
    private final ObjectMapper json;
    private final GatewayAudit audit;

    public MybatisApiKeyEventPublisher(OutboxEventMapper outbox, ObjectMapper json, GatewayAudit audit) {
        this.outbox = outbox;
        this.json = json;
        this.audit = audit;
    }

    @Override @Transactional(propagation = Propagation.MANDATORY)
    public void append(List<ApiKeyDomainEvent> events, String actor) {
        for (var event : events) {
            try {
                outbox.insertEvent(UUID.randomUUID().toString(), event.tenantId(), "ApiKey", event.aggregateId(),
                        event.eventType(), 1, json.writeValueAsString(event), "NEW", 0, event.occurredAt());
                audit.append(event.tenantId(), actor, event.eventType(), "ApiKey", event.aggregateId(), null, "SUCCESS", null);
            } catch (JsonProcessingException failure) {
                throw new IllegalStateException("Cannot serialize API-Key event", failure);
            }
        }
    }
}
