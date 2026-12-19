package com.ravel.system.config;

import com.ravel.security.context.TenantStateResolver;
import com.ravel.system.infrastructure.persistence.mapper.TenantMapper;
import org.springframework.stereotype.Component;

@Component
public class SystemTenantStateResolver implements TenantStateResolver {
    private final TenantMapper tenantMapper;

    public SystemTenantStateResolver(TenantMapper tenantMapper) {
        this.tenantMapper = tenantMapper;
    }

    @Override
    public boolean isAvailable(String tenantId) {
        var tenant = tenantMapper.selectById(tenantId);
        return tenant != null && tenant.getDeletedAt() == null
                && "ACTIVE".equalsIgnoreCase(tenant.getStatus());
    }
}
