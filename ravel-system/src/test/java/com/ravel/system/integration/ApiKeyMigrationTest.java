package com.ravel.system.integration;

import com.ravel.system.RavelSystemApplication;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(classes = RavelSystemApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.config.import=optional:",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.config.import-check.enabled=false"
        })
class ApiKeyMigrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ravel")
            .withUsername("ravel")
            .withPassword("ravel");

    @Autowired
    JdbcTemplate jdbcTemplate;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", POSTGRES::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", POSTGRES::getPassword);
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.cluster.nodes", () -> "127.0.0.1:6379");
    }

    @Test
    void flywayCreatesApiKeyAndGatewayTables() {
        assertThat(tableExists("apisix_ak_custom_binds")).isTrue();
        assertThat(tableExists("ravel_api_route_catalog")).isTrue();
        assertThat(tableExists("ravel_api_key_route_grant")).isTrue();
        assertThat(tableExists("ravel_openapi_source")).isTrue();
        assertThat(tableExists("ravel_api_gateway_sync_attempt")).isTrue();
        assertThat(tableExists("ravel_audit_event")).isTrue();
    }

    @Test
    void migrationSeedsApiKeyQuotaAndPermissions() {
        assertThat(jdbcTemplate.queryForObject("SELECT quota_json ? 'apiKeyRoutes' FROM ravel_product_package WHERE code = 'starter'", Boolean.class))
                .isTrue();
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ravel_permission WHERE permission_code = 'api-key:read'", Long.class))
                .isGreaterThan(0L);
    }

    @Test
    void apiKeyTableHasFailClosedConstraints() {
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_constraint WHERE conrelid = 'apisix_ak_custom_binds'::regclass AND conname IN ('ck_apisix_app_key', 'ck_apisix_secret', 'ck_apisix_binding', 'ck_apisix_deleted_binding')", Long.class))
                .isEqualTo(4L);
        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM pg_indexes WHERE tablename = 'apisix_ak_custom_binds' AND indexname = 'uk_apisix_app_key'", Long.class))
                .isEqualTo(1L);
    }

    private boolean tableExists(String tableName) {
        return Boolean.TRUE.equals(jdbcTemplate.queryForObject(
                "SELECT to_regclass(?) IS NOT NULL", Boolean.class, tableName));
    }
}
