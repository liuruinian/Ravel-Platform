package com.ravel.system.adapter.web;

import com.ravel.security.context.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/** A role name in a business tenant never confers platform scope. */
@Component("apiAccess")
public class ApiAccess {
    public boolean can(Authentication authentication, String permission) {
        return authentication instanceof JwtAuthenticationToken jwt
                && jwt.getToken().getClaimAsString(TenantContext.TENANT_CLAIM) != null
                && TenantContext.getExecutionContext() != null
                && authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_" + permission));
    }

    public boolean platform(Authentication authentication, String permission) {
        return can(authentication, permission) && TenantContext.requireExecutionContext().platformScope();
    }
}
