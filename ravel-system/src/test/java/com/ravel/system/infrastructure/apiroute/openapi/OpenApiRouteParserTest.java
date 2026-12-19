package com.ravel.system.infrastructure.apiroute.openapi;

import com.ravel.system.domain.apiroute.*;
import org.junit.jupiter.api.Test;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class OpenApiRouteParserTest {
    private final OpenApiSource source = OpenApiSource.create("orders", new OpenApiSettings("Orders", "orders-service",
            "https://docs.example.org/openapi.yaml", null, true));
    private final UpstreamAllowlistValidator validator = new UpstreamAllowlistValidator(
            List.of("https://docs.example.org:443"), List.of("https://api.example.org:443"), false,
            host -> new InetAddress[]{InetAddress.getByName("93.184.216.34")});
    private final OpenApiRouteParser parser = new OpenApiRouteParser(validator);
    private static final String DOCUMENT = """
            openapi: 3.0.3
            servers:
              - url: https://api.example.org/v1
            paths:
              /orders/{id}:
                get:
                  operationId: getOrder
                patch: {}
            """;

    private List<OpenApiOperation> parse(String value) {
        return parser.parse(value.getBytes(StandardCharsets.UTF_8), source).operations();
    }

    @Test void yamlAndJsonSupportStableOperationCodesAndServerBasePaths() {
        var ops = parse(DOCUMENT);
        assertThat(ops).hasSize(2);
        assertThat(ops.getFirst().path()).isEqualTo("/v1/orders/{id}");
        assertThat(ops.getFirst().upstream()).isEqualTo("https://api.example.org");
        assertThat(ops.getFirst().routeCode()).isEqualTo(parse(DOCUMENT).getFirst().routeCode());
        assertThat(ops.getLast().routeCode()).isEqualTo(parse(DOCUMENT).getLast().routeCode());
        assertThat(ops.getFirst().routeCode()).isNotEqualTo(ops.getLast().routeCode());
        String json = """
                {"openapi":"3.1.0","paths":{"/orders":{"get":{"servers":[{"url":"https://api.example.org"}]}}}}
                """;
        assertThat(parse(json)).extracting(OpenApiOperation::path).containsExactly("/orders");
    }

    @Test void unsafeOrAmbiguousDocumentsFailAtomically() {
        for (String input : List.of(DOCUMENT.replace("https:", "http:"), DOCUMENT.replace("example.org", "example.org:8081"),
                DOCUMENT.replace("get:", "trace:"), DOCUMENT.replace("patch:", "get:"), DOCUMENT.replace("{id}", "*"),
                DOCUMENT.replace("{id}", ".."), DOCUMENT.replace("{id}", "%2f"), DOCUMENT.replace("{id}", "{id}suffix"),
                DOCUMENT.replace("api.example.org", "EVIL.example.org"), DOCUMENT.replace("api.example.org","admin@api.example.org"),
                DOCUMENT.replace("getOrder", "getOrder\n      $ref: https://evil.example.org"),
                DOCUMENT.replace("patch: {}", "patch: {operationId: getOrder}"), DOCUMENT + "---\nopenapi: 3.0.3",
                "openapi: 3.0.3\npaths: null", "paths: {}", "{}")) {
            assertThatThrownBy(() -> parse(input)).as(input).isInstanceOf(ApiRouteViolation.class);
        }
        assertThatThrownBy(() -> parser.parse(new byte[2_097_153], source)).isInstanceOf(ApiRouteViolation.class);
    }

    @Test void rejectsAnyPrivateAddressAndSeparatesUpstreamAndDocumentAllowlists() {
        for (String address : List.of("127.0.0.1","10.1.1.1","169.254.169.254","100.64.10.10","0.0.0.0",
                "::1","fd00::1","fe80::2","::ffff:127.0.0.1")) {
            var restricted = new UpstreamAllowlistValidator(List.of(), List.of("https://api.example.org"), false,
                    host -> new InetAddress[]{InetAddress.getByName("93.184.216.34"), InetAddress.getByName(address)});
            assertThatThrownBy(() -> restricted.upstream(URI.create("https://api.example.org"))).isInstanceOf(ApiRouteViolation.class);
        }
        assertThatThrownBy(() -> validator.document(URI.create("https://api.example.org/spec"))).isInstanceOf(ApiRouteViolation.class);
        assertThatThrownBy(() -> validator.upstream(URI.create("https://docs.example.org"))).isInstanceOf(ApiRouteViolation.class);
        assertThatThrownBy(() -> validator.document(URI.create("https://docs.example.org/spec?token=x"))).isInstanceOf(ApiRouteViolation.class);
    }
}
