package com.ravel.system.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(name = "spring.flyway.enabled", havingValue = "true", matchIfMissing = true)
public class RavelFlywayConfiguration {
    @Bean(initMethod = "migrate")
    Flyway ravelFlyway(DataSource dataSource,
                       @Value("${spring.flyway.table:ravel_system_flyway_history}") String table) {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .table(table)
                .baselineOnMigrate(true)
                .load();
    }
}
