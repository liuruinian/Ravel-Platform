package com.ravel.system.infrastructure.apiroute.openapi;

import com.ravel.system.application.apiroute.port.OpenApiDocumentClient;
import com.ravel.system.domain.apiroute.ApiRouteViolation;
import com.ravel.system.domain.apiroute.OpenApiSource;
import org.apache.hc.client5.http.SystemDefaultDnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.util.Timeout;
import org.springframework.stereotype.Component;
import java.net.*;
import java.io.IOException;

/** Pin TLS requests to validated addresses. Keep the original hostname for SNI and certificate verification. */
@Component
public class HttpsOpenApiSourceClient implements OpenApiDocumentClient {
    private final UpstreamAllowlistValidator validator;
    private final OpenApiProperties properties;

    public HttpsOpenApiSourceClient(UpstreamAllowlistValidator validator, OpenApiProperties properties) {
        this.validator = validator;
        this.properties = properties;
    }

    @Override public void validate(OpenApiSource source) {
        validator.document(source.settings().address());
        validateReference(source);
    }

    private void validateReference(OpenApiSource source) {
        String ref = source.settings().credentialSecretRef();
        if (ref == null) return;
        String pinned = properties.credentialOrigins().get(ref);
        if (pinned == null || !UpstreamAllowlistValidator.origin(URI.create(pinned))
                .equals(UpstreamAllowlistValidator.origin(source.settings().address()))) {
            throw new ApiRouteViolation("OPENAPI_REFERENCE_INVALID", "Credential is not configured for this document host");
        }
    }

    @Override public byte[] fetch(OpenApiSource source) {
        URI uri = source.settings().address();
        var allowed = validator.document(uri);
        validateReference(source);
        var get = new HttpGet(uri);
        String ref = source.settings().credentialSecretRef();
        if (ref != null) {
            String token = System.getenv(ref);
            if (token == null || token.isBlank() || token.chars().anyMatch(Character::isISOControl)) {
                throw new ApiRouteViolation("OPENAPI_TOKEN_MISSING", "OpenAPI credential is unavailable");
            }
            get.setHeader("Authorization", "Bearer " + token);
        }
        var resolver = new SystemDefaultDnsResolver() {
            @Override public InetAddress[] resolve(String host) throws UnknownHostException {
                if (!uri.getHost().equalsIgnoreCase(host)) throw new UnknownHostException();
                return allowed.clone();
            }
        };
        var connections = PoolingHttpClientConnectionManagerBuilder.create().setDnsResolver(resolver)
                .setDefaultConnectionConfig(ConnectionConfig.custom().setConnectTimeout(Timeout.ofSeconds(3))
                        .setSocketTimeout(Timeout.ofSeconds(5)).build()).build();
        try (var http = HttpClients.custom().setConnectionManager(connections)
                .setDefaultRequestConfig(RequestConfig.custom().setResponseTimeout(Timeout.ofSeconds(5)).build())
                .disableRedirectHandling().disableCookieManagement().disableAutomaticRetries().disableContentCompression().build()) {
            return http.execute(get, response -> {
                var entity = response.getEntity();
                if (response.getCode() != 200 || entity == null) throw new IOException();
                if (entity.getContentLength() > OpenApiRouteParser.MAX_BYTES) throw ApiRouteViolation.invalid();
                return entity.getContent().readNBytes(OpenApiRouteParser.MAX_BYTES + 1);
            });
        } catch (IOException unavailable) {
            throw new ApiRouteViolation("OPENAPI_FETCH_FAILED", "Could not read the configured HTTPS document");
        }
    }
}
