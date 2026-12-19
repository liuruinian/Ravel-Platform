package com.ravel.gateway.filter;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TenantHeaderGlobalFilterTest {
    private final TenantHeaderGlobalFilter filter = new TenantHeaderGlobalFilter("X-Tenant-Id", "platform");

    @Test
    void platformAdministratorMaySelectTargetTenant() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/system/tenant/me").header("X-Tenant-Id", "demo").build());
        JwtAuthenticationToken authentication = token("platform", "ROLE_PLATFORM_ADMIN");
        ServerWebExchange authenticatedExchange = exchange.mutate().principal(Mono.just(authentication)).build();
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(authenticatedExchange, e -> {
            forwarded.set(e);
            return Mono.empty();
        }).contextWrite(org.springframework.security.core.context.ReactiveSecurityContextHolder.withAuthentication(authentication)).block();

        assertThat(forwarded.get().getRequest().getHeaders().getFirst("X-Tenant-Id")).isEqualTo("demo");
    }

    @Test
    void ordinaryTenantCannotSelectAnotherTenant() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/system/tenant/me").header("X-Tenant-Id", "other").build());
        JwtAuthenticationToken authentication = token("demo", "ROLE_TENANT_ADMIN");
        ServerWebExchange authenticatedExchange = exchange.mutate().principal(Mono.just(authentication)).build();

        filter.filter(authenticatedExchange, e -> Mono.empty())
                .contextWrite(org.springframework.security.core.context.ReactiveSecurityContextHolder.withAuthentication(authentication))
                .block();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exchange.getResponse().isCommitted()).isTrue();
    }

    private JwtAuthenticationToken token(String tenant, String role) {
        Jwt jwt = new Jwt("token", Instant.now().minusSeconds(1), Instant.now().plusSeconds(3600),
                Map.of(HttpHeaders.AUTHORIZATION, "Bearer token"), Map.of("tenant_id", tenant));
        return new JwtAuthenticationToken(jwt, List.of(new SimpleGrantedAuthority(role)));
    }
}
