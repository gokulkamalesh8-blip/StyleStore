package com.example.stylestore.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.filter.CorsFilter;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("SecurityConfig — CORS Preflight & X-Guest-Token Header")
class OrderCorsSecurityTest {

    private MockMvc mockMvc;

    @RestController
    static class TestOrderController {
        @GetMapping("/api/orders/{id}/invoice")
        public ResponseEntity<Void> invoice() {
            return ResponseEntity.ok().build();
        }
    }

    @BeforeEach
    void setUp() {
        SecurityConfig securityConfig = new SecurityConfig(null);
        ReflectionTestUtils.setField(
                securityConfig,
                "allowedOrigins",
                "http://localhost:5173,http://localhost:3000,http://127.0.0.1:5173,http://localhost"
        );
        CorsFilter corsFilter = new CorsFilter(securityConfig.corsConfigurationSource());
        mockMvc = MockMvcBuilders.standaloneSetup(new TestOrderController())
                .addFilters(corsFilter)
                .build();
    }

    @Test
    @DisplayName("Allowed origin preflight with X-Guest-Token succeeds and exposes header")
    void allowedOriginWithGuestTokenHeader_succeeds() throws Exception {
        mockMvc.perform(options("/api/orders/1/invoice")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "X-Guest-Token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("X-Guest-Token")));
    }

    @Test
    @DisplayName("Disallowed origin preflight is rejected with 403 Forbidden")
    void disallowedOrigin_rejected() throws Exception {
        mockMvc.perform(options("/api/orders/1/invoice")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/cart",
            "/api/categories",
            "/api/me/orders",
            "/api/products/search",
            "/api/reviews/product/1",
            "/api/wishlist"
    })
    @DisplayName("Disallowed origin preflight is rejected with 403 Forbidden across API endpoints")
    void disallowedOriginAcrossEndpoints_rejected(String path) throws Exception {
        mockMvc.perform(options(path)
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
