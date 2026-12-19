package com.ravel.apisix.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Maps a vetted OpenAPI path to one HTTP method. Never use an unguarded wildcard for a path parameter. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApisixRoute(String id, String uri, List<String> methods, Map<String, Object> upstream,
                          Map<String, Object> plugins, Map<String, String> labels, List<List<String>> vars, int priority) {
    private static final Pattern PARAMETER = Pattern.compile("\\{[a-zA-Z_][a-zA-Z0-9_-]*}");

    public static void checkId(String id) {
        if (id == null || !id.matches("[A-Za-z0-9._-]{1,64}") || id.equals("__ravel_none__")
                || id.equals(".") || id.equals("..")) throw new IllegalArgumentException("Invalid route id");
    }

    public static ApisixRoute secured(String code, String method, String path, URI server) {
        return secured(code, code, method, path, server);
    }

    /** The Admin resource ID remains stable. Only labels from the current active lifetime authorize a call. */
    public static ApisixRoute secured(String code, String aclLabel, String method, String path, URI server) {
        checkId(code);
        checkId(aclLabel);
        if (!method.matches("GET|POST|DELETE|PUT|OPTIONS|HEAD|PATCH") || !path.startsWith("/")
                || !PARAMETER.matcher(path).replaceAll("p").matches("[/A-Za-z0-9._~-]+")) {
            throw new IllegalArgumentException("Unsupported route path or method");
        }
        if (server.getHost() == null || !List.of("http", "https").contains(server.getScheme())) {
            throw new IllegalArgumentException("Invalid upstream");
        }
        int port = server.getPort() > 0 ? server.getPort() : ("https".equals(server.getScheme()) ? 443 : 80);
        var nodes = Map.of(server.getHost() + ":" + port, 1);
        Map<String, Object> upstream = Map.of("type", "roundrobin", "scheme", server.getScheme(),
                "pass_host", "node", "nodes", nodes);
        var allow = Map.of("ravel_api_routes", List.of(aclLabel), "ravel_route_" + aclLabel, List.of("1"));
        Map<String, Object> plugins = Map.of(
                "hmac-auth", Map.of("allowed_algorithms", List.of("hmac-sha256"),
                        "signed_headers", List.of("@request-target", "date"), "hide_credentials", true),
                "acl", Map.of("allow_labels", allow, "rejected_code", 403));
        int parameter = path.indexOf('{');
        String uri = parameter < 0 ? path : path.substring(0, parameter) + "*";
        String regex = "^" + PARAMETER.matcher(path.replace(".", "\\.")).replaceAll("[^/]+") + "$";
        var vars = parameter < 0 ? null : List.of(List.of("uri", "~~", regex));
        int priority = parameter < 0 ? 1000 : PARAMETER.matcher(path).replaceAll("").length();
        return new ApisixRoute(code, uri, List.of(method), upstream, plugins,
                Map.of("ravel_managed", "api-key"), vars, priority);
    }
}
