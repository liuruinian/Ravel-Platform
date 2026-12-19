package com.ravel.system.application.apikey;

import com.ravel.system.application.apikey.command.ReplaceApiKeyRouteGrantsCommand;
import com.ravel.system.application.apikey.port.ApiKeyEventPublisher;
import com.ravel.system.application.apikey.port.ApiKeyRouteQuotaPolicy;
import com.ravel.system.application.apikey.view.ApiKeyAuthorizationView;
import com.ravel.system.domain.apikey.port.ApiKeyRouteGrantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;

@Service
public class ApiKeyAuthorizationApplicationService {
    private final ApiKeyRouteGrantRepository grants;
    private final ApiKeyRouteQuotaPolicy quota;
    private final ApiKeyEventPublisher events;
    private final Clock clock;

    public ApiKeyAuthorizationApplicationService(ApiKeyRouteGrantRepository grants, ApiKeyRouteQuotaPolicy quota,
                                                ApiKeyEventPublisher events, Clock clock) {
        this.grants = grants;
        this.quota = quota;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ApiKeyAuthorizationView replace(ReplaceApiKeyRouteGrantsCommand command) {
        String tenant = ApiKeyScope.require(command.tenantId());
        var active = grants.lockActiveRoutes(command.routeIds());
        var selection = grants.load(tenant, command.apiKeyId());
        long limit = quota.limitFor(tenant);
        var event = selection.replaceAll(tenant, command.routeIds(), command.expectedVersion(), limit, active, clock.instant());
        grants.save(selection, command.operator());
        events.append(List.of(event), command.operator());
        return new ApiKeyAuthorizationView(selection.apiKeyId(), tenant, selection.selection(), selection.version(), limit);
    }
}
