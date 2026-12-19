package com.ravel.auth;

import com.ravel.api.auth.LoginResponse;
import com.ravel.api.auth.RavelClaims;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Set;

@Service
public class AuthTokenService {
    private final SecretKey signingKey;
    private final Duration tokenTtl;

    public AuthTokenService(@Value("${ravel.security.jwt.secret}") String secret,
                            @Value("${ravel.security.jwt.ttl:PT2H}") Duration tokenTtl) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (bytes.length < 32) {
            throw new IllegalArgumentException("RAVEL_JWT_SECRET must contain at least 32 bytes");
        }
        this.signingKey = new SecretKeySpec(bytes, "HmacSHA256");
        this.tokenTtl = tokenTtl;
    }

    public LoginResponse issue(String username, String tenantId, Set<String> roles) {
        return issue(username, tenantId, roles, Set.of());
    }

    public LoginResponse issue(String username, String tenantId, Set<String> roles, Set<String> permissions) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(tokenTtl);
        String token = Jwts.builder()
                .subject(username)
                .claim(RavelClaims.TENANT_ID, tenantId)
                .claim(RavelClaims.ROLES, roles)
                .claim(RavelClaims.PERMISSIONS, permissions)
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
        return new LoginResponse(token, "Bearer", tokenTtl.toSeconds(), tenantId, issuedAt);
    }
}
