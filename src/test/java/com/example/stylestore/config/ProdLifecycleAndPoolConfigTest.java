package com.example.stylestore.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Production Lifecycle & HikariCP Pool Configuration")
class ProdLifecycleAndPoolConfigTest {

    @Test
    @DisplayName("application-prod.properties configures graceful shutdown and bounded HikariCP pool")
    void prodConfiguresGracefulShutdownAndHikariPool() throws Exception {
        Properties prod = new Properties();
        try (var in = new ClassPathResource("application-prod.properties").getInputStream()) {
            prod.load(in);
        }

        assertThat(prod.getProperty("server.shutdown")).isEqualTo("graceful");
        assertThat(prod.getProperty("spring.lifecycle.timeout-per-shutdown-phase")).isEqualTo("${SHUTDOWN_TIMEOUT:20s}");
        assertThat(prod.getProperty("spring.datasource.hikari.maximum-pool-size")).isEqualTo("${DB_POOL_MAX_SIZE:10}");
        assertThat(prod.getProperty("spring.datasource.hikari.minimum-idle")).isEqualTo("${DB_POOL_MIN_IDLE:2}");
        assertThat(prod.getProperty("spring.datasource.hikari.connection-timeout")).isEqualTo("${DB_POOL_CONNECTION_TIMEOUT_MS:10000}");
        assertThat(prod.getProperty("spring.datasource.hikari.idle-timeout")).isEqualTo("${DB_POOL_IDLE_TIMEOUT_MS:300000}");
        assertThat(prod.getProperty("spring.datasource.hikari.max-lifetime")).isEqualTo("${DB_POOL_MAX_LIFETIME_MS:1500000}");
    }

    @Test
    @DisplayName("application-dev.properties and application-test.properties remain unaffected")
    void devAndTestRemainUnaffected() throws Exception {
        Properties dev = new Properties();
        try (var in = new ClassPathResource("application-dev.properties").getInputStream()) {
            dev.load(in);
        }
        Properties test = new Properties();
        try (var in = new ClassPathResource("application-test.properties").getInputStream()) {
            test.load(in);
        }

        assertThat(dev.getProperty("server.shutdown")).isNull();
        assertThat(test.getProperty("server.shutdown")).isNull();
    }
}
