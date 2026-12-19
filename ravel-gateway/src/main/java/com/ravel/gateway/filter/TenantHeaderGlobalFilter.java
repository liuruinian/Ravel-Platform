package com.ravel.gateway.filter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Rewrites the tenant header from the verified JWT. Only a platform-scoped
 * administrator can select a different target tenant explicitly.
 */
@Component
public class TenantHeaderGlobalFilter implements org.springframework.cloud.gateway.filter.GlobalFilter, Ordered {
    private final String tenantHeader;
    private final String platformTenantId;

    public TenantHeaderGlobalFilter(
            @Value("${ravel.security.tenant-header:X-Tenant-Id}") String tenantHeader,
            @Value("${ravel.security.platform-tenant-id:platform}") String platformTenantId) {
        this.tenantHeader = tenantHeader;
        this.platformTenantId = platformTenantId;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .cast(Authentication.class)
                // A completed Mono<Void> emits no value. Convert the authenticated
                // branch into a marker before switchIfEmpty, otherwise a response
                // already committed with 403 would be routed a second time and
                // Spring Cloud Gateway would surface a misleading 500.
                .flatMap(authentication -> rewrite(exchange, chain, authentication)
                        .thenReturn(Boolean.TRUE))
                .switchIfEmpty(chain.filter(exchange).thenReturn(Boolean.TRUE))
                .then();
    }

    private Mono<Void> rewrite(ServerWebExchange exchange, GatewayFilterChain chain,
                               Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            return chain.filter(exchange);
        }
        String claimTenant = jwtAuthentication.getToken().getClaimAsString("tenant_id");
        if (claimTenant == null || claimTenant.isBlank()) {
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }
        String requestedTenant = exchange.getRequest().getHeaders().getFirst(tenantHeader);
        boolean platformScope = platformTenantId.equals(claimTenant)
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_PLATFORM_ADMIN".equals(authority.getAuthority()));
        if (requestedTenant != null && !requestedTenant.isBlank()
                && !requestedTenant.equals(claimTenant) && !platformScope) {
            exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
            return exchange.getResponse().setComplete();
        }
        String effectiveTenant = platformScope && requestedTenant != null && !requestedTenant.isBlank()
                ? requestedTenant : claimTenant;
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> headers.set(tenantHeader, effectiveTenant))
                .build();
        return chain.filter(exchange.mutate().request(request).build());
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }
}
