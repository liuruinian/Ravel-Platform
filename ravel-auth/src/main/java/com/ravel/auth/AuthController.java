package com.ravel.auth;

import com.ravel.api.auth.LoginRequest;
import com.ravel.api.auth.LoginResponse;
import com.ravel.auth.security.TenantLoginContext;
import com.ravel.common.api.ApiResponse;
import com.ravel.common.exception.RavelException;
import com.ravel.security.context.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final AuthTokenService tokenService;

    public AuthController(AuthenticationManager authenticationManager, AuthTokenService tokenService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                            jakarta.servlet.http.HttpServletRequest httpRequest) {
        String headerTenant = TenantContext.getTenantId();
        String tenantId = request.tenantId() == null || request.tenantId().isBlank()
                ? (headerTenant == null ? "demo" : headerTenant) : request.tenantId().trim();
        if (headerTenant != null && !headerTenant.equals(tenantId)) {
            throw new RavelException("TENANT_MISMATCH", "tenantId does not match X-Tenant-Id");
        }
        Authentication authentication;
        try {
            TenantLoginContext.set(tenantId);
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        } catch (AuthenticationException exception) {
            throw new RavelException("AUTHENTICATION_FAILED", "账号、租户或订阅状态不允许登录");
        } finally {
            TenantLoginContext.clear();
        }
        Set<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(role -> role.startsWith("ROLE_"))
                .map(role -> role.substring("ROLE_".length()))
                .collect(Collectors.toUnmodifiableSet());
        Set<String> permissions = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(permission -> permission.startsWith("PERM_"))
                .map(permission -> permission.substring("PERM_".length()))
                .collect(Collectors.toUnmodifiableSet());
        Object traceAttribute = httpRequest.getAttribute(com.ravel.common.web.TraceIdFilter.TRACE_ID_ATTRIBUTE);
        String traceId = traceAttribute == null ? null : traceAttribute.toString();
        return ApiResponse.ok(tokenService.issue(authentication.getName(), tenantId, roles, permissions), traceId);
    }
}

