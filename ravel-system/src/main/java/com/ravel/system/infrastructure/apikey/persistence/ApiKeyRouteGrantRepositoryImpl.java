package com.ravel.system.infrastructure.apikey.persistence;

import com.ravel.system.domain.apikey.model.*;
import com.ravel.system.domain.apikey.port.ApiKeyRouteGrantRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public class ApiKeyRouteGrantRepositoryImpl implements ApiKeyRouteGrantRepository {
    private final ApiKeyRouteGrantMapper mapper;

    public ApiKeyRouteGrantRepositoryImpl(ApiKeyRouteGrantMapper mapper) {
        this.mapper = mapper;
    }

    @Override public Set<Long> lockActiveRoutes(List<Long> routeIds) {
        return routeIds.isEmpty() ? Set.of() : mapper.lockActiveRoutes(routeIds);
    }

    @Override public ApiKeyRouteGrantSet load(String tenant, long id) {
        Long version = mapper.lockVersion(tenant, id);
        if (version == null) throw ApiKeyViolation.missing();
        return ApiKeyRouteGrantSet.restore(new ApiKeyId(id), tenant, version,
                mapper.activeRouteIds(tenant, id), mapper.access(tenant, id));
    }

    @Override public List<String> activeRouteCodes(long id, String tenant) {
        return mapper.activeRouteCodes(tenant, id);
    }

    @Override public void save(ApiKeyRouteGrantSet grants, String operator) {
        String tenant = grants.tenantId();
        long id = grants.apiKeyId();
        if (mapper.advance(tenant, id, grants.version(), operator) != 1) throw ApiKeyViolation.conflict();
        mapper.revoke(tenant, id);
        if (!grants.selection().isEmpty()) mapper.grant(tenant, id, grants.selection(), grants.version(), operator);
    }
}
