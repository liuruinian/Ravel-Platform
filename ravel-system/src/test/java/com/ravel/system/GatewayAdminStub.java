package com.ravel.system;

import com.ravel.apisix.client.*;
import com.ravel.apisix.config.ApisixProperties;
import com.sun.net.httpserver.HttpServer;
import org.springframework.web.reactive.function.client.WebClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Stateful local Admin API test double. No application secrets leave loopback. */
final class GatewayAdminStub implements AutoCloseable {
    private final HttpServer server;
    private final Map<String, JsonNode> resources = new ConcurrentHashMap<>();
    private final JsonMapper json = new JsonMapper();
    private final AtomicInteger writes = new AtomicInteger();
    private volatile int failure;
    private volatile boolean rejectConsumerWrites;

    GatewayAdminStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/apisix/admin/", exchange -> {
            String path = exchange.getRequestURI().getPath().substring("/apisix/admin/".length());
            boolean consumerWrite = path.startsWith("consumers/") && !exchange.getRequestMethod().equals("GET");
            int status = consumerWrite && rejectConsumerWrites ? 403 : failure;
            if (!"local-test".equals(exchange.getRequestHeaders().getFirst("X-API-KEY"))) status = 403;
            if (status == 0) {
                status = 200;
                switch (exchange.getRequestMethod()) {
                    case "GET" -> { if (!resources.containsKey(path)) status = 404; }
                    case "PUT" -> {
                        resources.put(path, json.readTree(exchange.getRequestBody().readAllBytes()));
                        writes.incrementAndGet();
                    }
                    case "DELETE" -> { resources.remove(path); writes.incrementAndGet(); }
                    default -> status = 405;
                }
            }
            byte[] body = json.writeValueAsBytes(Map.of("value", resources.getOrDefault(path, json.createObjectNode())));
            try {
                exchange.getResponseHeaders().add("Content-Type","application/json");
                exchange.sendResponseHeaders(status,body.length);
                exchange.getResponseBody().write(body);
            } finally { exchange.close(); }
        });
        server.start();
    }

    ApisixAdminClient client(String code) {
        var target = new ApisixProperties.Target();
        target.setAdminUrl("http://127.0.0.1:"+server.getAddress().getPort());
        target.setCode(code);
        target.setAdminApiKey("local-test");
        return new WebClientApisixAdminClient(target, WebClient.builder());
    }

    void rejectConsumerWrites(boolean reject) { rejectConsumerWrites = reject; }
    void failWith(int code) { failure = code; }
    int writes() { return writes.get(); }
    JsonNode at(String path) { return resources.get(path); }
    @Override public void close() { server.stop(0); }
}
