package com.ravel.apisix.client;

import com.ravel.apisix.config.ApisixProperties;
import com.ravel.apisix.model.ApisixConsumer;
import com.ravel.apisix.model.ApisixRoute;
import io.netty.channel.ChannelOption;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.time.Duration;

/** Admin API only. Redirects, raw response logging and automatic retries are deliberately disabled. */
public final class WebClientApisixAdminClient implements ApisixAdminClient {
    private static final JsonMapper JSON = new JsonMapper();
    private final String targetCode;
    private final WebClient client;
    private final Duration requestTimeout;

    public WebClientApisixAdminClient(ApisixProperties.Target target, WebClient.Builder builder) {
        if (target.getCode() == null || !target.getCode().matches("[A-Za-z0-9_-]{1,128}")) {
            throw new IllegalArgumentException("APISIX target code is required");
        }
        URI base = URI.create(target.getAdminUrl());
        if (base.getHost() == null || !("https".equals(base.getScheme()) || "http".equals(base.getScheme()))
                || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null) {
            throw new IllegalArgumentException("Invalid APISIX admin URL");
        }
        if (target.getAdminApiKey() == null || target.getAdminApiKey().isBlank()) {
            throw new IllegalArgumentException("APISIX admin API key is required");
        }
        targetCode = target.getCode();
        var connect = target.getConnectTimeout();
        var read = target.getReadTimeout();
        if (connect.toMillis() < 1 || read.toMillis() < 1 || connect.plus(read).compareTo(Duration.ofSeconds(60)) > 0) {
            throw new IllegalArgumentException("Invalid APISIX request timeout");
        }
        requestTimeout = connect.plus(read);
        var http = HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, Math.toIntExact(connect.toMillis()))
                .responseTimeout(read).followRedirect(false).disableRetry(true);
        client = builder.clone().clientConnector(new ReactorClientHttpConnector(http))
                .baseUrl(base.toString().replaceAll("/+$", ""))
                .defaultHeader("X-API-KEY", target.getAdminApiKey())
                .codecs(config -> config.defaultCodecs().maxInMemorySize(1024 * 1024)).build();
    }

    @Override public String targetCode() { return targetCode; }

    @Override public void upsertConsumer(ApisixConsumer consumer) {
        write(consumerPath(consumer.username()), consumer, consumer.labels().get("ravel_tenant_id"));
    }

    @Override public void deleteConsumer(String username, String tenantId) {
        write(consumerPath(username), null, tenantId);
    }

    @Override public void upsertRoute(ApisixRoute route) {
        ApisixRoute.checkId(route.id());
        write("/apisix/admin/routes/" + route.id(), route, null);
    }

    @Override public void deleteRoute(String id) {
        ApisixRoute.checkId(id);
        write("/apisix/admin/routes/" + id, null, null);
    }

    private String consumerPath(String username) {
        if (username == null || !username.matches("[A-Za-z0-9_-]{1,128}")) {
            throw new ApisixRemoteException("APISIX_INVALID_USERNAME", false);
        }
        return "/apisix/admin/consumers/" + username;
    }

    private void write(String path, Object payload, String tenant) {
        if (path.startsWith("/apisix/admin/consumers/") && (tenant == null || tenant.isBlank())) {
            throw new ApisixRemoteException("APISIX_TENANT_REQUIRED", false);
        }
        try {
            // Never adopt or remove an existing unrelated consumer/route in a shared gateway.
            boolean exists = Boolean.TRUE.equals(client.get().uri(path).exchangeToMono(response -> {
                int status = response.statusCode().value();
                if (status == 404) return Mono.just(false);
                if (status != 200) return Mono.error(ApisixRemoteException.http(status));
                return response.bodyToMono(byte[].class).map(bytes -> {
                    var labels = JSON.readTree(bytes).at("/value/labels");
                    if (!"api-key".equals(labels.path("ravel_managed").asString(""))
                            || tenant != null && !tenant.equals(labels.path("ravel_tenant_id").asString(""))) {
                        throw new ApisixRemoteException("APISIX_RESOURCE_NOT_OWNED", false);
                    }
                    return true;
                }).switchIfEmpty(Mono.error(new ApisixRemoteException("APISIX_INVALID_RESPONSE", false)));
            }).block(requestTimeout));
            if (payload == null && !exists) return;
            var request = client.method(payload == null ? HttpMethod.DELETE : HttpMethod.PUT).uri(path);
            // Avoid logging serialization of HMAC secrets even with verbose WebClient logging.
            if (payload != null) request.contentType(MediaType.APPLICATION_JSON).bodyValue(JSON.writeValueAsBytes(payload));
            request.exchangeToMono(response -> {
                int status = response.statusCode().value();
                if (status == 200 || status == 201 || status == 204 || (status == 404 && payload == null)) {
                    return response.releaseBody();
                }
                return Mono.error(ApisixRemoteException.http(status));
            }).block(requestTimeout);
        } catch (ApisixRemoteException classified) {
            throw classified;
        } catch (RuntimeException failure) {
            throw new ApisixRemoteException("APISIX_CONNECTION_FAILED", true);
        }
    }
}
