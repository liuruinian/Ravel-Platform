package com.ravel.system.application.tenant.port;

import com.ravel.system.domain.tenant.TenantDomainEvent;

import java.util.List;

public interface TenantEventPublisher {
    void append(List<TenantDomainEvent> events);
}
