package com.example.stylestore.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Swagger / OpenAPI — F-10B Production Disablement")
class SwaggerProdDisabledTest {

    @Test
    @DisplayName("application-prod.properties disables springdoc api-docs and swagger-ui")
    void prodDisablesSwaggerAndOpenApi() throws Exception {
        Properties prod = new Properties();
        try (var in = new ClassPathResource("application-prod.properties").getInputStream()) {
            prod.load(in);
        }

        assertThat(prod.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(prod.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
    }

    @Test
    @DisplayName("application.properties and application-dev.properties do not disable Swagger/OpenAPI")
    void devKeepsSwaggerEnabled() throws Exception {
        Properties base = new Properties();
        try (var in = new ClassPathResource("application.properties").getInputStream()) {
            base.load(in);
        }
        Properties dev = new Properties();
        try (var in = new ClassPathResource("application-dev.properties").getInputStream()) {
            dev.load(in);
        }

        assertThat(base.getProperty("springdoc.api-docs.enabled")).isNotEqualTo("false");
        assertThat(base.getProperty("springdoc.swagger-ui.enabled")).isNotEqualTo("false");
        assertThat(dev.getProperty("springdoc.api-docs.enabled")).isNotEqualTo("false");
        assertThat(dev.getProperty("springdoc.swagger-ui.enabled")).isNotEqualTo("false");
    }
}
