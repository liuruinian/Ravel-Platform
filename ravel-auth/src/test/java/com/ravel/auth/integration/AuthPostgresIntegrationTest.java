package com.ravel.auth.integration;

import com.ravel.auth.RavelAuthApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(classes = RavelAuthApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = {
                "spring.config.import=optional:",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.config.import-check.enabled=false"
        })
@AutoConfigureMockMvc
class AuthPostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ravel")
            .withUsername("ravel")
            .withPassword("ravel");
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

    @Autowired com.ravel.auth.persistence.UserAccountMapper accounts;
    @Autowired org.springframework.jdbc.core.JdbcTemplate sql;
    @Autowired org.apache.ibatis.session.SqlSession session;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void disabledOrDeletedRolesCannotIssuePermissions() {
        var id = accounts.findByTenantAndUsername("demo", "admin").getId();
        sql.update("""
                INSERT INTO ravel_permission(tenant_id,permission_code,permission_type,resource_code,action_code)
                VALUES ('demo','api-key:rotate','API','api-key','rotate')
                """);
        sql.update("""
                INSERT INTO ravel_role_permission(tenant_id,role_id,permission_id)
                SELECT 'demo',ur.role_id,p.id FROM ravel_user_role ur JOIN ravel_permission p ON p.tenant_id=ur.tenant_id
                 WHERE ur.tenant_id='demo' AND ur.user_id=? AND p.permission_code='api-key:rotate'
                """, id);
        org.assertj.core.api.Assertions.assertThat(accounts.findPermissions("demo",id)).contains("api-key:rotate");
        sql.update("UPDATE ravel_role SET status='DISABLED' WHERE tenant_id='demo'");
        // The role update used JDBC. Simulate the next authentication request, outside MyBatis' local cache.
        session.clearCache();
        org.assertj.core.api.Assertions.assertThat(accounts.findPermissions("demo",id)).isEmpty();
        sql.update("UPDATE ravel_role SET status='ACTIVE', deleted_at=now() WHERE tenant_id='demo'");
        // The role update used JDBC. Simulate the next authentication request, outside MyBatis' local cache.
        session.clearCache();
        org.assertj.core.api.Assertions.assertThat(accounts.findRoleCodes("demo",id)).isEmpty();
        org.assertj.core.api.Assertions.assertThat(accounts.findPermissions("demo",id)).isEmpty();
    }

    @Test
    void loginLoadsUserAndRolesFromPostgres() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"change-me-now\",\"tenantId\":\"demo\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.data.tenantId").value("demo"));
    }
}
