package com.ravel.system;

import com.ravel.apisix.config.ApisixTargets;
import com.ravel.system.application.apiroute.port.OpenApiDocumentClient;
import com.ravel.system.infrastructure.event.OutboxRelay;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import static org.mockito.Mockito.*;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.Arrays;

import com.ravel.security.context.TenantContext;
import com.ravel.system.application.apikey.*;
import com.ravel.system.application.apikey.command.*;
import com.ravel.system.application.apikey.query.*;
import com.ravel.system.domain.apikey.model.AppKey;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import static org.assertj.core.api.Assertions.*;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK, properties = {
        "spring.config.import=optional:", "spring.cloud.nacos.discovery.enabled=false",
        "spring.cloud.nacos.config.enabled=false", "spring.cloud.nacos.config.import-check.enabled=false",
        "ravel.security.jwt.secret=integration-secret-should-be-replaced-32-bytes",
        "ravel.outbox.poll-delay-ms=3600000", "ravel.apisix.enabled=false",
        "ravel.apisix.api-key.kek=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=", "ravel.apisix.api-key.kek-version=v7"
})
@AutoConfigureMockMvc(printOnlyOnFailure=false, print=org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
@ActiveProfiles("api-key-test")
class ApiKeyApisixIntegrationTest {
    @Container static final PostgreSQLContainer<?> DATABASE = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", DATABASE::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", DATABASE::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", DATABASE::getPassword);
        registry.add("spring.flyway.url", DATABASE::getJdbcUrl);
        registry.add("spring.flyway.user", DATABASE::getUsername);
        registry.add("spring.flyway.password", DATABASE::getPassword);
    }


    private static final String API = "/api/system/";
    private static final String KEYS = API + "api-keys";
    private static final String ROUTES = API + "api-routes";
    private static final String SOURCES = API + "openapi-sources";
    private static final String FAILURES = API + "api-gateway-sync/failures";
    private static final String DOCUMENT = """
            {"openapi":"3.0.3","servers":[{"url":"https://localhost:9443/v1"}],
             "paths":{"/orders/{id}":{"get":{"operationId":"readOrder"}}}}
            """;
    private static final String SOURCE = """
            {"sourceCode":"orders","settings":{"displayName":"Orders","serviceName":"order-service",
            "documentUrl":"https://localhost:9443/api-docs","enabled":true}}
            """;
    private static final String NEW = """
            {"tenantId":"demo","appKey":"acme-test","profile":{"customerCode":"acme","customerName":"Acme"}}
            """;
    private static final String SYNC = "{\"sourceCode\":\"orders\",\"confirmed\":true}";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    @Autowired OutboxRelay relay;
    @MockitoBean ApisixTargets targets;
    @MockitoBean OpenApiDocumentClient documents;
    private final JsonMapper json = new JsonMapper();
    private GatewayAdminStub east;
    private GatewayAdminStub west;

    @BeforeEach void prepare() throws Exception {
        sql.update("delete from ravel_outbox_event");
        sql.update("delete from ravel_api_key_route_grant");
        sql.update("delete from ravel_api_route_catalog");
        sql.update("delete from ravel_openapi_source");
        sql.update("delete from apisix_ak_custom_binds");
        east = new GatewayAdminStub();
        west = new GatewayAdminStub();
        when(targets.clients()).thenReturn(List.of(east.client("east"), west.client("west")));
        document(DOCUMENT);
    }

    @AfterEach void stop() { east.close(); west.close(); }

    private void document(String content) {
        when(documents.fetch(any())).thenReturn(content.getBytes(StandardCharsets.UTF_8));
    }

    private RequestPostProcessor platform() {
        String[] permissions = {"ROLE_PLATFORM_ADMIN","PERM_api-key:read","PERM_api-key:bind","PERM_api-key:authorize",
                "PERM_api-key:delete","PERM_api-key:create","PERM_api-key:rotate","PERM_api-key:update",
                "PERM_api-route:read","PERM_api-route:sync","PERM_api-gateway-sync:manage"};
        return jwt().jwt(j -> j.subject("operator").claim("tenant_id", "platform"))
                .authorities(Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toArray(SimpleGrantedAuthority[]::new));
    }

    private JsonNode perform(MockHttpServletRequestBuilder request, String body) throws Exception {
        if (body != null) request.contentType("application/json").content(body);
        String result = mvc.perform(request.with(platform()).header("X-Tenant-Id","demo"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true))
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return json.readTree(result).path("data");
    }

    private JsonNode register() throws Exception {
        perform(post(SOURCES), SOURCE);
        JsonNode preview = perform(post(SOURCES + "/orders/preview"), null);
        assertThat(preview.path("discovered").asInt()).isEqualTo(1);
        assertThat(sql.queryForObject("select count(*) from ravel_api_route_catalog", Long.class)).isZero();
        String checksum = preview.path("checksum").asString();
        var result = perform(post(ROUTES+"/sync"), SYNC.replace("}",",\"expectedChecksum\":\""+checksum+"\"}"));
        assertThat(result.path("created").asInt()).isEqualTo(1);
        JsonNode route = perform(get(ROUTES), null).path("items").get(0);
        assertThat(route.path("syncStatus").asString()).isEqualTo("PENDING");
        assertThat(east.writes()).isZero();
        return route;
    }

    private long bindAndGrant(long route) throws Exception {
        var issued = perform(post(KEYS),NEW);
        long key = issued.at("/apiKey/id").asLong();
        long user = sql.queryForObject("SELECT id FROM ravel_user WHERE tenant_id='demo' AND username='admin'", Long.class);
        perform(post(KEYS+"/"+key+"/bind"),"{\"tenantId\":\"demo\",\"expectedVersion\":0,\"userId\":"+user+"}");
        var selection = perform(put(KEYS+"/"+key+"/routes"),
                "{\"tenantId\":\"demo\",\"expectedVersion\":0,\"routeIds\":["+route+"]}");
        assertThat(selection.path("version").asLong()).isOne();
        assertThat(selection.path("quota").asLong()).isEqualTo(50);
        assertThat(east.writes()).isZero();
        relay.relay();
        assertThat(east.at("consumers/acme-test").at("/plugins/hmac-auth/secret_key").asString()
                .equals(issued.path("plainSecret").asString())).isTrue();
        return key;
    }

    @Test void authenticatedHttpThroughDatabaseAndTwoGatewaysToStaleRevocation() throws Exception {
        var route = register();
        String code = route.path("routeCode").asString();
        String routePath = "routes/"+code;
        long key = bindAndGrant(route.path("id").asLong());
        String selected = KEYS + "/" + key;
        String consumer = "consumers/acme-test";
        for (var gateway : List.of(east,west)) {
            assertThat(gateway.at(routePath).at("/plugins/acl/allow_labels/ravel_api_routes/0").asString()).isEqualTo(code);
            assertThat(gateway.at(routePath).at("/plugins/hmac-auth/allowed_algorithms/0").asString()).isEqualTo("hmac-sha256");
            assertThat(gateway.at(consumer).at("/plugins/hmac-auth/key_id").asString()).isEqualTo("acme-test");
            assertThat(gateway.at(consumer).at("/labels/ravel_api_routes").asString()).contains(code);
        }
        var status = perform(get(ROUTES+"/"+route.path("id").asLong()+"/sync-status"), null);
        assertThat(status.path("targets").size()).isEqualTo(2);
        assertThat(status.at("/route/syncStatus").asString()).isEqualTo("SUCCEEDED");
        west.failWith(401);
        var next = perform(post(selected+"/rotate-secret"),version(1)).path("plainSecret").asString();
        relay.relay();
        assertThat(east.at(consumer).at("/plugins/hmac-auth/secret_key").asString().equals(next)).isTrue();
        assertThat(west.at(consumer).at("/plugins/hmac-auth/secret_key").asString().equals(next)).isFalse();
        var dead = perform(get(FAILURES), null).at("/items/0");
        assertThat(dead.path("status").asString()).isEqualTo("DEAD");
        assertThat(dead.path("targetCode").asString()).isEqualTo("west");
        int prior = east.writes();
        west.failWith(0);
        perform(post(FAILURES+"/"+dead.path("id").asString()+"/replay"), null);
        relay.relay();
        assertThat(east.writes()).isEqualTo(prior);
        assertThat(west.at(consumer).at("/plugins/hmac-auth/secret_key").asString().equals(next)).isTrue();
        document(DOCUMENT.replace("/orders/{id}","/invoices/{id}"));
        var result = perform(post(ROUTES+"/sync"), SYNC);
        assertThat(result.path("stale").asInt()).isOne();
        assertThat(result.path("created").asInt()).isOne();
        var selection = perform(get(selected+"/routes"),null);
        assertThat(selection.path("routeIds").isEmpty()).isTrue();
        assertThat(selection.path("version").asLong()).isEqualTo(2);
        relay.relay();
        for (var gateway : List.of(east,west)) {
            assertThat(gateway.at(routePath)).isNull();
            assertThat(gateway.at(consumer).at("/labels/ravel_api_routes").asString()).doesNotContain(code);
        }
        perform(post(selected+"/disable"),version(2));
        relay.relay();
        assertThat(east.at(consumer)).isNull();
        perform(post(selected+"/enable"),version(3));
        relay.relay();
        assertThat(east.at(consumer)).isNotNull();
        perform(post(selected+"/unbind"),version(4));
        perform(delete(selected+"?tenantId=demo&expectedVersion=5"),null);
        relay.relay();
        assertThat(east.at(consumer)).isNull();
        assertThat(west.at(consumer)).isNull();
        assertThat(sql.queryForObject("select count(*) from ravel_outbox_event where payload::text like ? or payload::text like '%AK:v7:%'",
                Integer.class, "%"+next+"%")).isZero();
        assertThat(sql.queryForObject("select count(*) from ravel_audit_event a where a::text like ?",Integer.class,"%"+next+"%")).isZero();
    }

    @Test void reactivatingARouteNeverRestoresStaleConsumerLabelsOnAnUnhealthyTarget() throws Exception {
        var route = register();
        long id = route.path("id").asLong();
        String routeCode = route.path("routeCode").asString();
        long key = bindAndGrant(id);
        String consumerPath = "consumers/acme-test";
        String aclPath = "/plugins/acl/allow_labels/ravel_api_routes/0";
        west.rejectConsumerWrites(true);
        perform(post(ROUTES+"/"+id+"/disable"), "{\"expectedVersion\":0}");
        relay.relay();
        assertThat(west.at("routes/"+routeCode)).isNull();
        assertThat(west.at(consumerPath).at("/labels/ravel_api_routes").asString()).contains(routeCode);
        perform(post(ROUTES), "{\"sourceCode\":\"orders\",\"routeCode\":\""+routeCode+"\",\"confirmed\":true}");
        relay.relay();
        String newLabel = west.at("routes/"+routeCode).at(aclPath).asString();
        assertThat(newLabel).isNotBlank().isNotEqualTo(routeCode);
        assertThat(west.at(consumerPath).at("/labels/ravel_api_routes").asString()).doesNotContain(newLabel);
        assertThat(west.at("routes/"+routeCode).at("/plugins/acl/allow_labels").has("ravel_route_"+routeCode)).isFalse();
        assertThat(perform(get(KEYS+"/"+key+"/routes"),null).path("routeIds").isEmpty()).isTrue();

        west.rejectConsumerWrites(false);
        perform(put(KEYS+"/"+key+"/routes"), "{\"tenantId\":\"demo\",\"expectedVersion\":2,\"routeIds\":["+id+"]}");
        perform(post(ROUTES+"/sync"), SYNC);
        relay.relay();
        for (var gateway : List.of(east, west)) {
            assertThat(gateway.at("routes/"+routeCode).at(aclPath).asString()).isEqualTo(newLabel);
            assertThat(gateway.at(consumerPath).at("/labels/ravel_api_routes").asString()).contains(newLabel);
        }
    }

    private String version(long version) {
        return "{\"tenantId\":\"demo\",\"expectedVersion\":"+version+"}";
    }
    @Test void previewChangeAndMalformedDocumentCannotWithdrawExistingGrants() throws Exception {
        var route = register();
        long key = bindAndGrant(route.path("id").asLong());
        var preview = perform(post(SOURCES+"/orders/preview"),null);
        document(DOCUMENT.replace("readOrder","changed"));
        var result = perform(post(ROUTES+"/sync"), SYNC.replace("}",",\"expectedChecksum\":\""+preview.path("checksum").asString()+"\"}"));
        assertThat(result.at("/sources/0/errorCode").asString()).isEqualTo("OPENAPI_PREVIEW_CHANGED");
        document(DOCUMENT.replace("localhost:9443", "localhost:9444"));
        assertThat(perform(post(ROUTES+"/sync"),SYNC).path("failed").asInt()).isOne();
        assertThat(perform(get(KEYS+"/"+key+"/routes"),null).path("routeIds").size()).isOne();
        document(DOCUMENT);
        perform(post(ROUTES+"/"+route.path("id").asLong()+"/disable"),"{\"expectedVersion\":0}");
        relay.relay();
        assertThat(east.at("routes/"+route.path("routeCode").asString())).isNull();
        assertThat(perform(post(ROUTES+"/sync"),SYNC).path("skipped").asInt()).isOne();
        assertThat(perform(get(KEYS+"/"+key+"/routes"),null).path("routeIds").isEmpty()).isTrue();
        var source = perform(get(SOURCES),null).get(0);
        perform(delete(SOURCES+"/orders?expectedVersion="+source.path("version").asLong()),null);
        assertThat(perform(get(SOURCES),null).isEmpty()).isTrue();
    }
}
