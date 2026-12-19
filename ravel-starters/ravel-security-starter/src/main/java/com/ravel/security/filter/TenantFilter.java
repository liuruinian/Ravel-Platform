package com.ravel.security.filter;

import com.ravel.security.config.RavelSecurityProperties;
import com.ravel.security.context.TenantContext;
import com.ravel.security.context.TenantExecutionContext;
import com.ravel.security.context.TenantStateResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Resolves tenant identity from a JWT claim, with an explicit header fallback.
 */
public class TenantFilter extends OncePerRequestFilter {

    private static final Pattern SAFE_TENANT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,63}");

    private final RavelSecurityProperties properties;
    private final TenantStateResolver tenantStateResolver;

    public TenantFilter(RavelSecurityProperties properties, ObjectProvider<TenantStateResolver> resolverProvider) {
        this.properties = properties;
        this.tenantStateResolver = resolverProvider.getIfAvailable();
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String tenantHeader = properties.getTenantHeader();
        String headerTenant = normalize(tenantHeader == null || tenantHeader.isBlank()
                ? null : request.getHeader(tenantHeader));
        String claimTenant = resolveJwtTenant();

        boolean platformTargetTenant = claimTenant != null
                && headerTenant != null
                && !claimTenant.equals(headerTenant)
                && claimTenant.equals(properties.getPlatformTenantId())
                && hasAuthority("ROLE_PLATFORM_ADMIN");
        if (claimTenant != null && headerTenant != null && !claimTenant.equals(headerTenant)
                && !platformTargetTenant) {
            response.sendError(HttpStatus.FORBIDDEN.value(), "Tenant header does not match the access token");
            return;
        }

        String tenant = platformTargetTenant ? headerTenant : (claimTenant != null ? claimTenant : headerTenant);
        if (tenant != null && !SAFE_TENANT.matcher(tenant).matches()) {
            response.sendError(HttpStatus.BAD_REQUEST.value(), "Invalid tenant identifier");
            return;
        }

        try {
            if (tenant != null && tenantStateResolver != null && !tenantStateResolver.isAvailable(tenant)) {
                response.sendError(HttpStatus.FORBIDDEN.value(), "Tenant is suspended or unavailable");
                return;
            }
            if (tenant != null) {
                Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
                String actorId = authentication == null ? null : authentication.getName();
                boolean platformScope = claimTenant != null
                        && claimTenant.equals(properties.getPlatformTenantId())
                        && hasAuthority("ROLE_PLATFORM_ADMIN");
                TenantContext.setExecutionContext(new TenantExecutionContext(
                        tenant, actorId, platformScope, false, "http"));
            }
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
        }
    }

    private boolean hasAuthority(String authority) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(granted -> authority.equals(granted.getAuthority()));
    }

    private String resolveJwtTenant() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return null;
        }
        Jwt jwt = jwtAuthentication.getToken();
        String tenant = firstNonBlank(
                jwt.getClaimAsString(TenantContext.TENANT_CLAIM),
                jwt.getClaimAsString("tenantId"),
                jwt.getClaimAsString("tenant"));
        return normalize(tenant);
    }
}



