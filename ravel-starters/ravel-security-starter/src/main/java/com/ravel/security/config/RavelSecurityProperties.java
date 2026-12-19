package com.ravel.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for the Ravel stateless security starter.
 */
@ConfigurationProperties(prefix = "ravel.security")
public class RavelSecurityProperties {

    /**
     * JWT decoder settings. At least one of issuer-uri, jwk-set-uri, or secret is expected in production.
     */
    private final Jwt jwt = new Jwt();
    private boolean enabled = true;
    /**
     * Header used by clients that need to select a tenant explicitly.
     */
    private String tenantHeader = "X-Tenant-Id";
    private String platformTenantId = "platform";
    /**
     * Endpoints that remain available before a bearer token is present.
     */
    private List<String> permitAll = new ArrayList<>(List.of(
            "/actuator/health",
            "/actuator/health/**",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html"
    ));

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getTenantHeader() {
        return tenantHeader;
    }

    public void setTenantHeader(String tenantHeader) {
        this.tenantHeader = tenantHeader;
    }

    public String getPlatformTenantId() {
        return platformTenantId;
    }

    public void setPlatformTenantId(String platformTenantId) {
        this.platformTenantId = platformTenantId;
    }

    public List<String> getPermitAll() {
        return permitAll;
    }

    public void setPermitAll(List<String> permitAll) {
        this.permitAll = permitAll == null ? new ArrayList<>() : new ArrayList<>(permitAll);
    }

    public Jwt getJwt() {
        return jwt;
    }

    public static class Jwt {
        /**
         * OIDC issuer URI. The decoder validates iss when this is configured.
         */
        private String issuerUri;
        /**
         * JWK endpoint. Useful when discovery is unavailable in an isolated network.
         */
        private String jwkSetUri;
        /**
         * Base64-encoded HMAC key. Prefer an external secret manager in production.
         */
        private String secret;
        /**
         * Minimum length for HMAC keys.
         */
        private int minimumSecretLength = 32;

        public String getIssuerUri() {
            return issuerUri;
        }

        public void setIssuerUri(String issuerUri) {
            this.issuerUri = issuerUri;
        }

        public String getJwkSetUri() {
            return jwkSetUri;
        }

        public void setJwkSetUri(String jwkSetUri) {
            this.jwkSetUri = jwkSetUri;
        }

        public String getSecret() {
            return secret;
        }

        public void setSecret(String secret) {
            this.secret = secret;
        }

        public int getMinimumSecretLength() {
            return minimumSecretLength;
        }

        public void setMinimumSecretLength(int minimumSecretLength) {
            this.minimumSecretLength = minimumSecretLength;
        }
    }
}
