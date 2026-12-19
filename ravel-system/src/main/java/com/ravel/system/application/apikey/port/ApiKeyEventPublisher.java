package com.ravel.system.application.apikey.port;

import com.ravel.system.domain.apikey.event.ApiKeyDomainEvent;
import java.util.List;

public interface ApiKeyEventPublisher {
    void append(List<ApiKeyDomainEvent> events, String operator);
}
