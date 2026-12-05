package com.example.stylestore.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for the Product and Auth APIs using the configured test MySQL database.
 *
 * Run with:  .\mvnw.cmd test -Dtest=ProductControllerIT
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Product & Auth API integration tests")
class ProductControllerIT {

    @Autowired MockMvc mvc;

    @Test
    @DisplayName("GET /api/products returns paginated response")
    void getProducts_returnsPaginatedJson() throws Exception {
        mvc.perform(get("/api/products")
                        .param("page", "0")
                        .param("size", "5")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber())
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    @DisplayName("GET /api/products?keyword=shirt returns filtered results")
    void getProducts_withKeyword_returnsFiltered() throws Exception {
        mvc.perform(get("/api/products")
                        .param("keyword", "shirt")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    @DisplayName("GET /api/products/{id} with invalid id returns 404")
    void getProductById_invalidId_returns404() throws Exception {
        mvc.perform(get("/api/products/99999")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/categories returns list of categories")
    void getCategories_returnsList() throws Exception {
        mvc.perform(get("/api/categories")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    @DisplayName("POST /api/auth/register — valid body creates user (201) and sets HttpOnly JWT cookie")
    void register_validBody_returnsCookieAndUser() throws Exception {
        String uniqueEmail = "it-test-" + System.currentTimeMillis() + "@stylestore.test";
        String body = """
                {
                  "name": "Integration Tester",
                  "email": "%s",
                  "password": "TestPass1@"
                }
                """.formatted(uniqueEmail);

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(cookie().exists("stylestore_jwt"))
                .andExpect(cookie().httpOnly("stylestore_jwt", true))
                .andExpect(jsonPath("$.user.email").value(uniqueEmail))
                .andExpect(jsonPath("$.user.role").value("ROLE_CUSTOMER"));
    }

    @Test
    @DisplayName("POST /api/auth/register — duplicate email returns 400")
    void register_duplicateEmail_returns400() throws Exception {
        String email = "dup-" + System.currentTimeMillis() + "@stylestore.test";
        String body = """
                {"name":"Dup User","email":"%s","password":"DupPass1@"}
                """.formatted(email);
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/auth/login — wrong credentials returns 401")
    void login_wrongCredentials_returns401() throws Exception {
        String body = """
                {"email":"nobody@stylestore.test","password":"wrong"}
                """;
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isUnauthorized());
    }
}
