package com.ravel.apisix.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/** Wire DTO. A single APISIX 3.21 label value is limited to 256 non-space characters. */
public record ApisixConsumer(String username, Map<String, String> labels, Map<String, Object> plugins) {
    public static ApisixConsumer hmac(String username, String tenant, String secret, List<String> authorizedRoutes) {
        if (secret == null || secret.isBlank()) throw new IllegalArgumentException("Missing HMAC credential");
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("ravel_managed", "api-key");
        labels.put("ravel_tenant_id", tenant);
        StringJoiner compact = new StringJoiner(",", "[", "]");
        for (String route : authorizedRoutes.stream().distinct().sorted().toList()) {
            ApisixRoute.checkId(route);
            if (compact.length() + route.length() + 3 <= 256) {
                compact.add("\"" + route + "\"");
            } else {
                // ACL matches any label. Overflow uses one exact label per remaining route.
                labels.put("ravel_route_" + route, "1");
            }
        }
        labels.put("ravel_api_routes", authorizedRoutes.isEmpty() ? "[\"__ravel_none__\"]" : compact.toString());
        return new ApisixConsumer(username, Map.copyOf(labels),
                Map.of("hmac-auth", Map.of("key_id", username, "secret_key", secret)));
    }

    @Override public String toString() { return "ApisixConsumer[credentials redacted]"; }
}
