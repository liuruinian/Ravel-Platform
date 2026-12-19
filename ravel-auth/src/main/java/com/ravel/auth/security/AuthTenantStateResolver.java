package com.ravel.auth.security;

import com.ravel.auth.persistence.UserAccountMapper;
import com.ravel.security.context.TenantStateResolver;
import org.springframework.stereotype.Component;

@Component
public class AuthTenantStateResolver implements TenantStateResolver {
    private final UserAccountMapper userAccountMapper;

    public AuthTenantStateResolver(UserAccountMapper userAccountMapper) {
        this.userAccountMapper = userAccountMapper;
    }

    @Override
    public boolean isAvailable(String tenantId) {
        return "ACTIVE".equalsIgnoreCase(userAccountMapper.findTenantStatus(tenantId));
    }
}
