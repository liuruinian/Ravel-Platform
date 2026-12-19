package com.ravel.system.adapter.web;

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
@AutoConfigureMockMvc(print = org.springframework.boot.webmvc.test.autoconfigure.MockMvcPrint.NONE)
class ApiKeyControllerMockMvcTest {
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


    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    private static final String KEYS = "/api/system/api-keys";
    private static final String NEW = """
            {"tenantId":"demo","appKey":"mock-admin","profile":{"customerCode":"mock","customerName":"Mock admin","contactEmail":"team@example.org","contactPhone":"13800138000"}}
            """;

    private RequestPostProcessor user(String tenant, String... permissions) {
        return jwt().jwt(j -> j.subject("tester").claim("tenant_id", tenant))
                .authorities(Arrays.stream(permissions).map(SimpleGrantedAuthority::new).toArray(SimpleGrantedAuthority[]::new));
    }

    @Test void credentialsAreVisibleOnceAndReadOnlyPermissionsCannotGrantOrMutate() throws Exception {
        var reader = user("demo", "PERM_api-key:read");
        var creator = user("demo", "PERM_api-key:create");
        mvc.perform(post(KEYS).with(reader).contentType("application/json").content(NEW)).andExpect(status().isForbidden());
        mvc.perform(post(KEYS).with(creator).contentType("application/json").content(NEW.replace("mock-admin", "mock.admin")))
                .andExpect(status().isBadRequest());
        mvc.perform(post(KEYS).with(creator).contentType("application/json").content(NEW)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.data.plainSecret").isNotEmpty());
        long id = sql.queryForObject("SELECT id FROM apisix_ak_custom_binds WHERE app_key='mock-admin'", Long.class);
        mvc.perform(get(KEYS+"/"+id).with(reader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.appKey").value("mock-admin")).andExpect(jsonPath("$.data.plainSecret").doesNotExist())
                .andExpect(jsonPath("$.data.secretKey").doesNotExist());
        mvc.perform(get(KEYS).with(reader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].contactPhone").value("138******00"))
                .andExpect(jsonPath("$.data.items[0].contactEmail").value("****************"));
        mvc.perform(get(KEYS).with(user("demo", "PERM_api-key:read", "PERM_api-key:update")))
                .andExpect(jsonPath("$.data.items[0].contactEmail").value("team@example.org"));
        mvc.perform(get(KEYS+"/summary").with(reader)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1)).andExpect(jsonPath("$.data.bound").value(0))
                .andExpect(jsonPath("$.data.pending").value(1)).andExpect(jsonPath("$.data.gatewayConfigured").value(false));
        mvc.perform(get(KEYS+"?group=BOUND").with(reader)).andExpect(jsonPath("$.data.total").value(0));
        mvc.perform(get(KEYS+"?group=PENDING").with(reader)).andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get(KEYS+"/summary?tenantId=platform").with(reader)).andExpect(status().isForbidden());
        for (String endpoint : List.of("bind","unbind","enable","disable","rotate-secret")) {
            mvc.perform(post(KEYS+"/"+id+"/"+endpoint).with(reader).contentType("application/json")
                    .content("{\"tenantId\":\"demo\",\"expectedVersion\":0,\"userId\":1}")).andExpect(status().isForbidden());
        }
        mvc.perform(put(KEYS+"/"+id+"/routes").with(reader).contentType("application/json")
                .content("{\"tenantId\":\"demo\",\"expectedVersion\":0,\"routeIds\":[]}")).andExpect(status().isForbidden());
        mvc.perform(delete(KEYS+"/"+id+"?tenantId=demo&expectedVersion=0").with(reader)).andExpect(status().isForbidden());
    }

    @Test void tenantSelectionAndPlatformScopeAreCheckedIndependently() throws Exception {
        var platform = user("platform", "ROLE_PLATFORM_ADMIN", "PERM_api-key:read");
        var demo = user("demo", "ROLE_PLATFORM_ADMIN", "PERM_api-key:read", "PERM_api-route:sync", "PERM_api-gateway-sync:manage");
        mvc.perform(get(KEYS).header("X-Tenant-Id","demo").with(platform)).andExpect(status().isOk());
        mvc.perform(get(KEYS+"?tenantId=platform").with(demo)).andExpect(status().isForbidden());
        mvc.perform(get(KEYS).header("X-Tenant-Id","platform").with(demo)).andExpect(status().isForbidden());
        mvc.perform(get("/api/system/openapi-sources").with(demo)).andExpect(status().isForbidden());
        mvc.perform(get("/api/system/api-gateway-sync/failures").with(demo)).andExpect(status().isForbidden());
        mvc.perform(post("/api/system/api-routes/sync").with(demo).contentType("application/json")
                .content("{\"confirmed\":true}")).andExpect(status().isForbidden());
        mvc.perform(get("/api/system/api-routes").with(demo)).andExpect(status().isForbidden());
        mvc.perform(get("/api/system/api-routes").with(user("demo","PERM_api-route:read"))).andExpect(status().isOk());
    }
}
