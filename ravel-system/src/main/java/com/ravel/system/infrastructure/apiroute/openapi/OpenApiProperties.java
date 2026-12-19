package com.ravel.system.infrastructure.apiroute.openapi;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.List;
import java.util.Map;

@ConfigurationProperties(prefix = "ravel.apisix.openapi")
public record OpenApiProperties(List<String> allowedDocuments, List<String> allowedUpstreams,
                                boolean allowPrivateDevelopment, Map<String, String> credentialOrigins) {
    public OpenApiProperties {
        allowedDocuments = allowedDocuments == null ? List.of() : List.copyOf(allowedDocuments);
        allowedUpstreams = allowedUpstreams == null ? List.of() : List.copyOf(allowedUpstreams);
        credentialOrigins = credentialOrigins == null ? Map.of() : Map.copyOf(credentialOrigins);
    }
}
