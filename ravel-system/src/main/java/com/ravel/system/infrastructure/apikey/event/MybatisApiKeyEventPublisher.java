package com.ravel.system.infrastructure.apikey.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.domain.apikey.event.ApiKeyDomainEvent;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import com.ravel.system.infrastructure.apikey.gateway.GatewaySyncAttempts;
import org.springframework.stereotype.Component;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Component
public class MybatisApiKeyEventPublisher implements ApiKeyEventPublisher {
    private final OutboxEventMapper outbox;
    private final ObjectMapper json;
    private final GatewayAudit audit;
    private final JdbcTemplate sql;
    private final GatewaySyncAttempts attempts;

    public MybatisApiKeyEventPublisher(OutboxEventMapper outbox, ObjectMapper json, GatewayAudit audit, JdbcTemplate sql,
                                        GatewaySyncAttempts attempts) {
        this.attempts = attempts;
        this.sql = sql;
        this.outbox = outbox;
        this.json = json;
        this.audit = audit;
    }

    @Override @Transactional(propagation = Propagation.MANDATORY)
    public void append(List<ApiKeyDomainEvent> events, String actor) {
        for (var event : events) {
            try {
                String eventId = UUID.randomUUID().toString();
                outbox.insertEvent(eventId, event.tenantId(), "ApiKey", event.aggregateId(),
                        event.eventType(), 1, json.writeValueAsString(event), "NEW", 0, event.occurredAt());
                sql.update("""
                        UPDATE apisix_ak_custom_binds k SET watched_access=w.signature FROM ravel_api_key_watch w
                         WHERE k.tenant_id=? AND k.id=? AND w.tenant_id=k.tenant_id AND w.id=k.id
                           AND k.watched_access IS DISTINCT FROM w.signature
                        """, event.tenantId(), Long.parseLong(event.aggregateId()));
                long version = sql.queryForObject("""
                        SELECT greatest(version,grant_version) FROM apisix_ak_custom_binds WHERE tenant_id=? AND id=?
                        """, Long.class, event.tenantId(), Long.parseLong(event.aggregateId()));
                attempts.initialize(eventId, "ApiKey", event.aggregateId(), version);
                audit.append(event.tenantId(), actor, event.eventType(), "ApiKey", event.aggregateId(), null, "SUCCESS", null);
            } catch (JsonProcessingException failure) {
                throw new IllegalStateException("Cannot serialize API-Key event", failure);
            }
        }
    }
}
