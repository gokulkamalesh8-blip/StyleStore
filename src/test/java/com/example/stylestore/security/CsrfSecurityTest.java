package com.example.stylestore.security;

import com.example.stylestore.controller.AuthController;
import com.example.stylestore.dto.AuthDtos.AuthResponse;
import com.example.stylestore.dto.AuthDtos.UserSummary;
import com.example.stylestore.repository.UserRepository;
import com.example.stylestore.service.AuthService;
import com.example.stylestore.service.SecurityAuditService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AuthController.class, CsrfSecurityTest.TestSecurityEndpoints.class})
@Import({SecurityConfig.class, CsrfSecurityTest.TestSecurityEndpoints.class})
@DisplayName("SecurityConfig — CSRF & CORS Protection")
class CsrfSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private JwtAuthenticationFilter jwtAuthFilter;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private AuthService authService;

    @MockBean
    private UserRepository userRepository;

    @MockBean
    private LoginRateLimiter loginRateLimiter;

    @MockBean
    private SecurityAuditService securityAuditService;

    @RestController
    static class TestSecurityEndpoints {
        @PostMapping("/api/orders/checkout")
        public ResponseEntity<Void> checkout() {
            return ResponseEntity.ok().build();
        }

        @PostMapping("/api/payments/webhook")
        public ResponseEntity<Void> webhook(
                @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
            if (!"valid-signature".equals(signature)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
            }
            return ResponseEntity.ok().build();
        }
    }

    @BeforeEach
    void passThroughJwtFilter() throws Exception {
        doAnswer(invocation -> {
            HttpServletRequest req = invocation.getArgument(0);
            HttpServletResponse res = invocation.getArgument(1);
            FilterChain chain = invocation.getArgument(2);
            chain.doFilter(req, res);
            return null;
        }).when(jwtAuthFilter).doFilter(any(), any(), any());
    }

    @Test
    @DisplayName("1. Missing CSRF token on cookie-authenticated POST returns 403")
    void missingCsrfTokenOnPost_returns403() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("access_token", "dummy-jwt"))
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("2. Invalid/mismatched CSRF token returns 403")
    void mismatchedCsrfToken_returns403() throws Exception {
        mockMvc.perform(post("/api/orders/checkout")
                        .cookie(new Cookie("XSRF-TOKEN", "expected-token"))
                        .header("X-XSRF-TOKEN", "wrong-token")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("3. Valid XSRF-TOKEN cookie + matching X-XSRF-TOKEN header is accepted")
    void validCsrfToken_isAccepted() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("XSRF-TOKEN", "valid-csrf-token"))
                        .header("X-XSRF-TOKEN", "valid-csrf-token")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("4. GET /api/auth/csrf does not require CSRF and issues XSRF-TOKEN cookie")
    void getCsrfEndpoint_issuesXsrfTokenCookie() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    @DisplayName("5. Guest checkout (POST /api/orders/checkout) works with a valid CSRF token")
    void guestCheckoutWithValidCsrf_succeeds() throws Exception {
        mockMvc.perform(post("/api/orders/checkout")
                        .cookie(new Cookie("XSRF-TOKEN", "guest-csrf-token"))
                        .header("X-XSRF-TOKEN", "guest-csrf-token")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("6. Login clears XSRF-TOKEN, logout requires CSRF and clears both cookies, and GET /api/auth/csrf issues fresh token")
    void loginAndLogoutWithCsrf_succeed() throws Exception {
        when(authService.login(any())).thenReturn(new AuthResponse(
                "jwt-token-value",
                new UserSummary(1L, "Test User", "test@example.com", "ROLE_CUSTOMER")
        ));

        mockMvc.perform(post("/api/auth/login")
                        .cookie(new Cookie("XSRF-TOKEN", "login-csrf-token"))
                        .header("X-XSRF-TOKEN", "login-csrf-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"Password123!\"}"))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(allOf(containsString("XSRF-TOKEN="), containsString("Max-Age=0")))));

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/logout")
                        .cookie(new Cookie("XSRF-TOKEN", "logout-csrf-token"))
                        .header("X-XSRF-TOKEN", "logout-csrf-token")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(allOf(containsString("stylestore_jwt="), containsString("Max-Age=0")))))
                .andExpect(header().stringValues(HttpHeaders.SET_COOKIE,
                        hasItem(allOf(containsString("XSRF-TOKEN="), containsString("Max-Age=0")))));

        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    @DisplayName("6b. Authorization: Bearer mutation with valid CSRF token is accepted")
    void bearerMutationWithValidCsrf_isAccepted() throws Exception {
        mockMvc.perform(post("/api/orders/checkout")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt())
                        .cookie(new Cookie("XSRF-TOKEN", "bearer-csrf-token"))
                        .header("X-XSRF-TOKEN", "bearer-csrf-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("7. POST /api/payments/webhook is exempt from CSRF but requires valid signature")
    void webhookExemptFromCsrf_stillRequiresSignature() throws Exception {
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/payments/webhook")
                        .header("X-Razorpay-Signature", "valid-signature")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("8. CORS preflight allows X-XSRF-TOKEN from localhost:5173 and rejects evil origin")
    void corsPreflight_allowsXsrfTokenFromLocalhostAndRejectsEvil() throws Exception {
        mockMvc.perform(options("/api/orders/checkout")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "X-XSRF-TOKEN"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
                .andExpect(header().string("Access-Control-Allow-Headers", containsString("X-XSRF-TOKEN")));

        mockMvc.perform(options("/api/orders/checkout")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
