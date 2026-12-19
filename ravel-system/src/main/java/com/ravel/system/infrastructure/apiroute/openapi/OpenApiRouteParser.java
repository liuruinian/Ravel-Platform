package com.ravel.system.infrastructure.apiroute.openapi;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.ravel.system.application.apiroute.port.ApiDocumentParser;
import com.ravel.system.domain.apiroute.*;
import org.springframework.stereotype.Component;
import org.yaml.snakeyaml.LoaderOptions;
import java.net.URI;
import java.security.MessageDigest;
import java.util.*;

/** Parse static OpenAPI 3.x path operations only. Never dereference external documents. */
@Component
public class OpenApiRouteParser implements ApiDocumentParser {
    static final int MAX_BYTES = 2 * 1024 * 1024;
    private static final int MAX_OPERATIONS = 5000;
    private static final Set<String> PATH_METADATA = Set.of("parameters", "summary", "description", "servers");
    private static final Set<String> METHODS = Set.of("get","post","put","patch","delete","head","options");
    private final UpstreamAllowlistValidator validator;
    private final ObjectMapper yaml;
    private final ObjectMapper json;

    public OpenApiRouteParser(UpstreamAllowlistValidator validator) {
        this.validator = validator;
        var loader = new LoaderOptions();
        loader.setAllowDuplicateKeys(false);
        loader.setAllowRecursiveKeys(false);
        loader.setMaxAliasesForCollections(0);
        loader.setNestingDepthLimit(60);
        loader.setCodePointLimit(MAX_BYTES);
        yaml = strict(new ObjectMapper(YAMLFactory.builder().loaderOptions(loader).build()));
        json = strict(new ObjectMapper());
    }

    private ObjectMapper strict(ObjectMapper mapper) {
        mapper.getFactory().setStreamReadConstraints(StreamReadConstraints.builder()
                .maxNestingDepth(60).maxStringLength(MAX_BYTES).maxNumberLength(256).build());
        return mapper.enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY,
                DeserializationFeature.FAIL_ON_TRAILING_TOKENS).enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    }

    @Override public ParsedApiDocument parse(byte[] content, OpenApiSource source) {
        if (content == null || content.length == 0 || content.length > MAX_BYTES) throw ApiRouteViolation.invalid();
        try {
            int start = 0;
            while (start < content.length && Character.isWhitespace(content[start])) start++;
            var mapper = start < content.length && content[start] == '{' ? json : yaml;
            JsonNode root = mapper.readTree(content);
            if (root == null || !root.path("openapi").asText().matches("3\\.[0-9]+\\.[0-9]+.*")
                    || !root.path("paths").isObject()) throw ApiRouteViolation.invalid();
            rejectExternalReferences(root);
            var names = new HashSet<String>();
            var paths = new HashSet<String>();
            var routes = new ArrayList<OpenApiOperation>();
            var origins = new HashMap<URI, String>();
            for (var entry : root.path("paths").properties()) {
                var path = entry.getKey();
                if (path.startsWith("x-")) continue;
                var item = entry.getValue();
                if (!path.startsWith("/") || !item.isObject()) throw ApiRouteViolation.invalid();
                for (var field : item.properties()) {
                    String method = field.getKey();
                    if (PATH_METADATA.contains(method) || method.startsWith("x-")) continue;
                    var op = field.getValue();
                    if (!METHODS.contains(method) || !op.isObject() || op.has("$ref")) throw ApiRouteViolation.invalid();
                    String operationId = op.has("operationId") ? op.path("operationId").textValue() : null;
                    if (op.has("operationId") && (operationId == null || !names.add(operationId))) {
                        throw ApiRouteViolation.invalid();
                    }
                    var owner = op.has("servers") ? op : item.has("servers") ? item : root;
                    var servers = owner.path("servers");
                    if (!servers.isArray() || servers.isEmpty() || !servers.get(0).path("url").isTextual()) {
                        throw ApiRouteViolation.invalid();
                    }
                    var server = URI.create(servers.get(0).path("url").textValue());
                    var origin = origins.computeIfAbsent(server, validator::upstream);
                    String base = server.getRawPath().replaceFirst("/$", "");
                    var operation = OpenApiOperation.of(source.code(), operationId, method.toUpperCase(Locale.ROOT),
                            base + path, source.settings().serviceName(), origin);
                    if (!paths.add(operation.matchKey()) || routes.size() >= MAX_OPERATIONS) throw ApiRouteViolation.invalid();
                    routes.add(operation);
                }
            }
            String checksum = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
            return new ParsedApiDocument(checksum, routes);
        } catch (ApiRouteViolation rejected) {
            throw rejected;
        } catch (Exception invalid) {
            throw ApiRouteViolation.invalid();
        }
    }

    private void rejectExternalReferences(JsonNode node) {
        if (node.has("$ref") && !node.path("$ref").asText().startsWith("#/")) throw ApiRouteViolation.invalid();
        if (node.isContainerNode()) node.forEach(this::rejectExternalReferences);
    }
}
