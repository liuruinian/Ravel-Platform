package com.ravel.apisix.client;

import com.ravel.apisix.config.ApisixProperties;
import com.ravel.apisix.model.ApisixConsumer;
import com.ravel.apisix.model.ApisixRoute;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.*;

class WebClientApisixAdminClientTest {
    private final List<Request> requests = new CopyOnWriteArrayList<>();
    private final JsonMapper json = new JsonMapper();
    private final ApisixProperties.Target target = new ApisixProperties.Target();
    private HttpServer server;
    private volatile int status;
    private volatile boolean foreign;
    private volatile long delay;

    @BeforeEach void mockAdmin() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String method = exchange.getRequestMethod();
            requests.add(new Request(method, exchange.getRequestURI().toString(),
                    exchange.getRequestHeaders().getFirst("X-API-KEY"),
                    new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
            int responseStatus = status != 0 ? status : method.equals("GET") && !foreign ? 404 : 200;
            byte[] body = "{\"value\":{\"labels\":{\"ravel_managed\":\"api-key\",\"ravel_tenant_id\":\"other\"}},\"error_msg\":\"remote-sensitive-value\"}".getBytes(StandardCharsets.UTF_8);
            try {
                if (delay > 0) Thread.sleep(delay);
                exchange.sendResponseHeaders(responseStatus, body.length);
                exchange.getResponseBody().write(body);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally { exchange.close(); }
        });
        server.start();
        target.setCode("local");
        target.setAdminUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        target.setAdminApiKey("admin-test-value");
    }

    @AfterEach void close() { server.stop(0); }

    private ApisixAdminClient client() {
        return new WebClientApisixAdminClient(target, WebClient.builder());
    }

    @Test void sendsHmacAndFailClosedLabelsAndExactRoutes() {
        var client = client();
        var consumer = ApisixConsumer.hmac("app-1", "demo", "one-time-value", List.of());
        client.upsertConsumer(consumer);
        var route = ApisixRoute.secured("rv-orders", "GET", "/orders/{id}", URI.create("https://api.example.com"));
        client.upsertRoute(route);
        var writes = requests.stream().filter(r -> r.method.equals("PUT")).toList();
        assertThat(writes).hasSize(2);
        assertThat(writes.getFirst().uri).isEqualTo("/apisix/admin/consumers/app-1");
        assertThat(writes.getLast().uri).isEqualTo("/apisix/admin/routes/rv-orders");
        assertThat(requests).allMatch(r -> r.admin.equals("admin-test-value"));
        var body = json.readTree(writes.getFirst().body);
        assertThat(body.at("/plugins/hmac-auth/key_id").asString()).isEqualTo("app-1");
        assertThat(body.at("/plugins/hmac-auth/secret_key").asString()).isEqualTo("one-time-value");
        assertThat(body.at("/labels/ravel_api_routes").asString()).isEqualTo("[\"__ravel_none__\"]");
        var payload = json.readTree(writes.getLast().body);
        assertThat(payload.at("/plugins/acl/allow_labels/ravel_api_routes/0").asString()).isEqualTo("rv-orders");
        assertThat(payload.at("/plugins/hmac-auth/allowed_algorithms/0").asString()).isEqualTo("hmac-sha256");
        assertThat(payload.at("/vars/0/2").asString()).isEqualTo("^/orders/[^/]+$");
        assertThat(consumer.toString()).doesNotContain("one-time-value");
        assertThat(target.toString()).doesNotContain("admin-test-value");
    }

    @Test void largeSelectionsRespectTheGatewayLabelLimit() {
        var codes = IntStream.range(0, 500).mapToObj(i -> "rv-orders-" + i + "-a123456789b123456789").toList();
        var consumer = ApisixConsumer.hmac("app-1", "demo", "temporary", codes);
        assertThat(consumer.labels().values()).allMatch(value -> value.length() <= 256);
        for (String code : codes) {
            assertThat(consumer.labels().get("ravel_api_routes").contains("\"" + code + "\"")
                    || "1".equals(consumer.labels().get("ravel_route_" + code))).isTrue();
        }
    }

    @Test void deletionIsIdempotentAndForeignResourcesAreProtected() {
        client().deleteConsumer("app-1", "demo");
        client().deleteRoute("rv-orders");
        assertThat(requests).allMatch(r -> r.method.equals("GET"));
        foreign = true;
        assertThatThrownBy(() -> client().deleteConsumer("app-1", "demo")).isInstanceOf(ApisixRemoteException.class);
        assertThatThrownBy(() -> client().upsertConsumer(ApisixConsumer.hmac("app-1", "demo", "secret", List.of())))
                .isInstanceOf(ApisixRemoteException.class);
        assertThat(requests).noneMatch(r -> r.method.equals("DELETE"));
    }

    @Test void errorsAreClassifiedAndNeverEchoTheGatewayResponse() {
        var admin = client();
        for (int code : List.of(401, 408, 429, 500)) {
            status = code;
            var error = catchThrowableOfType(ApisixRemoteException.class, () -> admin.deleteRoute("rv-orders"));
            assertThat(error.retryable()).isEqualTo(code != 401);
            assertThat(error.getMessage()).doesNotContain("admin-test-value", "remote-sensitive-value");
        }
        delay = 500;
        status = 0;
        target.setReadTimeout(Duration.ofMillis(70));
        var error = catchThrowableOfType(ApisixRemoteException.class, () -> client().deleteConsumer("app-1", "demo"));
        assertThat(error.retryable()).isTrue();
    }

    private record Request(String method, String uri, String admin, String body) { }
}
