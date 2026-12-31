package com.example.stylestore.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests that spin up a real MySQL 8 container via Testcontainers.
 * Automatically skipped if Docker is unavailable; runs in CI or whenever Docker Desktop is active.
 *
 * Run with:  .\mvnw.cmd test -Dtest=TestcontainersProductIT
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Testcontainers — Product & Auth API with real MySQL 8")
class TestcontainersProductIT {

    @Container
    @SuppressWarnings("resource")
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("stylestore_test")
            .withUsername("test")
            .withPassword("test")
            .withReuse(false);

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("app.jwt.secret", () -> "stylestore-it-only-jwt-signing-key-do-not-use-in-prod-32b");
    }

    @Autowired MockMvc mvc;

    @Test
    @DisplayName("GET /api/products — returns 200 with page structure on fresh container DB")
    void getProducts_freshDb_returns200() throws Exception {
        mvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "10")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalPages").isNumber());
    }

    @Test
    @DisplayName("POST /api/auth/register and login — full roundtrip in container DB")
    void register_andLogin_roundtrip() throws Exception {
        String email = "tc-test@example.com";
        String registerBody = """
                {"name":"TC User","email":"%s","password":"Passw0rd!"}
                """.formatted(email);

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody))
                .andExpect(status().isCreated())
                .andExpect(cookie().exists("stylestore_jwt"))
                .andExpect(jsonPath("$.user.email").value(email));

        String loginBody = """
                {"email":"%s","password":"Passw0rd!"}
                """.formatted(email);
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.email").value(email));
    }
}
