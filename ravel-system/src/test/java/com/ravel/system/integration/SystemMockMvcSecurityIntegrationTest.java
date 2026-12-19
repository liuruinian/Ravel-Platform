package com.ravel.system.integration;

import com.ravel.system.RavelSystemApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(classes = RavelSystemApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.config.import=optional:",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.config.import-check.enabled=false",
                "ravel.outbox.poll-delay-ms=3600000",
                "ravel.tenant.cleanup.cron=0 0 0 1 1 *"
        })
@AutoConfigureMockMvc
class SystemMockMvcSecurityIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ravel").withUsername("ravel").withPassword("ravel");

    @Autowired
    MockMvc mockMvc;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", POSTGRES::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", POSTGRES::getPassword);
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
        registry.add("ravel.security.jwt.secret", () -> "integration-secret-should-be-replaced-32-bytes");
    }

    @Test
    void platformAdministratorCanReadSelectedTenant() throws Exception {
        mockMvc.perform(get("/api/system/tenant/me")
                        .header("X-Tenant-Id", "demo")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt.claim("tenant_id", "platform"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))))
                .andExpect(status().isOk());
    }

    @Test
    void suspendedTenantCannotReadOrWrite() throws Exception {
        mockMvc.perform(post("/api/system/tenants")
                        .contentType("application/json")
                        .content("{\"tenantId\":\"suspended-test\",\"name\":\"Suspended Test\"}")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt.claim("tenant_id", "platform"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/system/tenants/suspended-test/suspend")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt.claim("tenant_id", "platform"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/system/tenant/me")
                        .with(SecurityMockMvcRequestPostProcessors.jwt().jwt(jwt -> jwt.claim("tenant_id", "suspended-test"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_TENANT_ADMIN"))))
                .andExpect(status().isForbidden());
    }
}
