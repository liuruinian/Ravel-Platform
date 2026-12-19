package com.ravel.system.domain.apikey.event;

import java.time.Instant;
import java.util.List;

public record ApiKeyRouteGrantsReplaced(String aggregateId, String tenantId, List<Long> routeIds,
                                        long version, Instant occurredAt) implements ApiKeyDomainEvent {
    @Override public String eventType() { return "ApiKeyRouteGrantsReplaced"; }
}
