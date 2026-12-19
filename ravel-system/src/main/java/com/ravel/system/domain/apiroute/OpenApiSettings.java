package com.ravel.system.domain.apiroute;

import java.net.URI;

public record OpenApiSettings(String displayName, String serviceName, String documentUrl,
                              String credentialSecretRef, boolean enabled) {
    public OpenApiSettings {
        if (displayName == null || displayName.isBlank() || displayName.length() > 256
                || serviceName == null || serviceName.isBlank() || serviceName.length() > 128) {
            throw new ApiRouteViolation("OPENAPI_SOURCE_INVALID", "Invalid source or service name");
        }
        if (credentialSecretRef != null && credentialSecretRef.isBlank()) credentialSecretRef = null;
        if (credentialSecretRef != null && !credentialSecretRef.matches("RAVEL_OPENAPI_TOKEN_[A-Z0-9_]{1,100}")) {
            throw new ApiRouteViolation("OPENAPI_REFERENCE_INVALID", "Only an OpenAPI credential reference is allowed");
        }
        if (documentUrl == null || documentUrl.length() > 1024) throw ApiRouteViolation.forbiddenAddress();
        try {
            URI url = URI.create(documentUrl);
            if (!"https".equals(url.getScheme()) || url.getHost() == null || url.getRawUserInfo() != null
                    || url.getRawFragment() != null || url.getRawQuery() != null) throw ApiRouteViolation.forbiddenAddress();
        } catch (IllegalArgumentException invalid) { throw ApiRouteViolation.forbiddenAddress(); }
    }

    public URI address() { return URI.create(documentUrl); }
}
