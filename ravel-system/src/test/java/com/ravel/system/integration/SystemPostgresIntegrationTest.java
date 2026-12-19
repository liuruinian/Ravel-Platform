package com.ravel.system.integration;

import com.ravel.system.RavelSystemApplication;
import com.ravel.system.application.tenant.command.CreateTenantCommand;
import com.ravel.system.application.tenant.command.CreateTenantCommandHandler;
import com.ravel.system.infrastructure.event.OutboxEventMapper;
import com.ravel.system.infrastructure.persistence.mapper.TenantMapper;
import com.ravel.system.infrastructure.persistence.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full persistence integration test. Enable it with RAVEL_RUN_INTEGRATION=true
 * on a machine that has Docker available.
 */
@Testcontainers
@EnabledIfEnvironmentVariable(named = "RAVEL_RUN_INTEGRATION", matches = "true")
@SpringBootTest(classes = RavelSystemApplication.class, webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.config.import=optional:",
                "spring.cloud.nacos.discovery.enabled=false",
                "spring.cloud.nacos.config.enabled=false",
                "spring.cloud.nacos.config.import-check.enabled=false"
        })
class SystemPostgresIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ravel")
            .withUsername("ravel")
            .withPassword("ravel");
    @Autowired
    TenantMapper tenantMapper;
    @Autowired
    UserMapper userMapper;
    @Autowired
    CreateTenantCommandHandler createTenantCommandHandler;
    @Autowired
    OutboxEventMapper outboxEventMapper;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", POSTGRES::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", POSTGRES::getPassword);
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", POSTGRES::getUsername);
        registry.add("spring.flyway.password", POSTGRES::getPassword);
        registry.add("spring.cloud.nacos.discovery.enabled", () -> false);
        registry.add("spring.cloud.nacos.config.enabled", () -> false);
        registry.add("spring.cloud.nacos.config.import-check.enabled", () -> false);
        registry.add("spring.data.redis.cluster.nodes", () -> "127.0.0.1:6379");
    }

    @Test
    void flywayCreatesTenantAndUserModel() {
        assertThat(tenantMapper.selectById("demo")).isNotNull();
        assertThat(userMapper.selectList(null)).anyMatch(user ->
                "demo".equals(user.getTenantId()) && "admin".equals(user.getUsername()));
    }

    @Test
    void tenantCommandWritesDomainEventToOutboxInSamePersistenceContext() {
        var view = createTenantCommandHandler.handle(new CreateTenantCommand("event-tenant", "Event Tenant"));

        assertThat(view.status()).isEqualTo("ACTIVE");
        assertThat(outboxEventMapper.selectList(null)).anyMatch(event ->
                "TenantCreated".equals(event.getEventType())
                        && "event-tenant".equals(event.getTenantId()));
    }
}
