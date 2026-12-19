package com.ravel.system.domain.apikey.port;

import com.ravel.system.domain.apikey.model.ApiKeyRouteGrantSet;
import java.util.List;
import java.util.Set;

public interface ApiKeyRouteGrantRepository {
    ApiKeyRouteGrantSet load(String tenantId, long apiKeyId);
    Set<Long> lockActiveRoutes(List<Long> routeIds);
    void save(ApiKeyRouteGrantSet grants, String operator);
    List<String> activeRouteCodes(long apiKeyId, String tenantId);
}
