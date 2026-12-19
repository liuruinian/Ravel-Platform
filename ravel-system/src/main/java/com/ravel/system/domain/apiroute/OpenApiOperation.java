package com.ravel.system.domain.apiroute;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Only full path segments can be parameters. A change of HTTP method or path creates a new authorization identity. */
public record OpenApiOperation(String sourceCode, String operationId, String method, String path,
                               String serviceName, String upstream) {
    private static final Pattern PARAM = Pattern.compile("\\{[A-Za-z_][A-Za-z0-9_-]*}");
    public OpenApiOperation {
        if (sourceCode == null || !sourceCode.matches("[A-Za-z0-9_-]{1,128}")
                || serviceName == null || serviceName.isBlank() || serviceName.length() > 128
                || method == null || !method.matches("GET|PUT|POST|PATCH|DELETE|HEAD|OPTIONS")
                || path == null || !path.startsWith("/") || path.length() > 512 || path.contains("//")
                || operationId != null && (operationId.length() > 256 || operationId.isBlank()
                     || operationId.chars().anyMatch(Character::isISOControl))) throw ApiRouteViolation.invalid();
        for (String segment : path.substring(1).split("/")) {
            if (segment.isEmpty() && path.equals("/")) continue;
            if (segment.equals(".") || segment.equals("..")
                    || !(segment.matches("[A-Za-z0-9._~-]+") || PARAM.matcher(segment).matches())) {
                throw ApiRouteViolation.invalid();
            }
        }
        if (upstream == null || upstream.length() > 1024) throw ApiRouteViolation.forbiddenAddress();
        try {
            URI uri = URI.create(upstream);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null
                    || uri.getRawFragment() != null || uri.getRawQuery() != null || !uri.getRawPath().isEmpty()) {
                throw ApiRouteViolation.forbiddenAddress();
            }
        } catch (IllegalArgumentException invalid) { throw ApiRouteViolation.forbiddenAddress(); }
    }

    public static OpenApiOperation of(String source, String operationId, String method, String path,
                                      String service, String upstream) {
        return new OpenApiOperation(source, operationId, method, path, service, upstream);
    }

    public String routeCode() {
        String op = operationId == null ? "" : operationId;
        String prefix = op.replaceAll("[^a-zA-Z0-9_-]", "-");
        prefix = prefix.substring(0, Math.min(prefix.length(), 24));
        String canonical = String.join("\n", sourceCode, op, method, path);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return "rv-" + (prefix.isEmpty() ? "" : prefix + "-") + HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException(unavailable); }
    }

    public String matchKey() { return method + " " + PARAM.matcher(path).replaceAll("{}"); }
}
