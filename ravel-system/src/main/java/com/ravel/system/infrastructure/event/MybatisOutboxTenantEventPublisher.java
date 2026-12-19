package com.ravel.system.infrastructure.event;

import com.ravel.system.application.apikey.port.ApiKeyLifecycle;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.system.application.tenant.port.TenantEventPublisher;
import com.ravel.system.domain.tenant.TenantDomainEvent;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class MybatisOutboxTenantEventPublisher implements TenantEventPublisher {
    private final ApiKeyLifecycle apiKeys;
    private final OutboxEventMapper mapper;
    private final ObjectMapper objectMapper;

    public MybatisOutboxTenantEventPublisher(OutboxEventMapper mapper, ObjectMapper objectMapper, ApiKeyLifecycle apiKeys) {
        this.apiKeys = apiKeys;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void append(List<TenantDomainEvent> events) {
        for (TenantDomainEvent event : events) {
            OutboxEventPO record = new OutboxEventPO();
            record.setId(UUID.randomUUID().toString());
            record.setTenantId(event.tenantId());
            record.setAggregateType("Tenant");
            record.setAggregateId(event.tenantId());
            record.setEventType(event.eventType());
            record.setSchemaVersion(1);
            try {
                record.setPayload(objectMapper.writeValueAsString(event));
            } catch (Exception exception) {
                throw new IllegalStateException("Tenant event cannot be serialized", exception);
            }
            record.setStatus("NEW");
            record.setRetryCount(0);
            record.setOccurredAt(event.occurredAt() == null ? Instant.now() : event.occurredAt());
            mapper.insertEvent(record.getId(), record.getTenantId(), record.getAggregateType(), record.getAggregateId(),
                    record.getEventType(), record.getSchemaVersion(), record.getPayload(), record.getStatus(),
                    record.getRetryCount(), record.getOccurredAt());
            apiKeys.tenantChanged(event.tenantId(), event.eventType());
        }
    }
}
