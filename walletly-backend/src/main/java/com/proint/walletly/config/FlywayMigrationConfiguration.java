package com.proint.walletly.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.flywaydb.core.Flyway;

@Configuration
public class FlywayMigrationConfiguration {

    @Bean
    FlywayMigrationStrategy flywayMigrationStrategy(
            @Value("${walletly.flyway.repair-on-startup:false}") boolean repairOnStartup) {
        return (Flyway flyway) -> {
            if (repairOnStartup) {
                flyway.repair();
            }
            flyway.migrate();
        };
    }
}
