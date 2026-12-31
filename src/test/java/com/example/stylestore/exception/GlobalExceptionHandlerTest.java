package com.example.stylestore.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("GlobalExceptionHandler — F-08A Error Sanitization & Status Preservation")
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestController
    static class TestController {
        @GetMapping("/test/sql-error")
        public void sqlError() throws SQLException {
            throw new SQLException("Duplicate entry 'secret' for key 'users.email_unique'");
        }

        @GetMapping("/test/conflict")
        public void conflict() {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Idempotency conflict");
        }

        @GetMapping("/test/bad-creds")
        public void badCreds() {
            throw new BadCredentialsException("Invalid email or password");
        }

        @GetMapping("/test/denied")
        public void denied() {
            throw new AccessDeniedException("Access denied");
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("500 Internal Server Error redacts SQL/internal exception details")
    void unhandledSqlException_returnsGeneric500() throws Exception {
        mockMvc.perform(get("/test/sql-error").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred. Please try again later."))
                .andExpect(jsonPath("$.message", not(containsString("Duplicate entry"))))
                .andExpect(jsonPath("$.message", not(containsString("users.email_unique"))));
    }

    @Test
    @DisplayName("ResponseStatusException 409 retains its intended status and reason")
    void responseStatus409_retained() throws Exception {
        mockMvc.perform(get("/test/conflict").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Idempotency conflict"));
    }

    @Test
    @DisplayName("Specific 401 and 403 handlers remain functional")
    void specific401And403_retained() throws Exception {
        mockMvc.perform(get("/test/bad-creds")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/test/denied")).andExpect(status().isForbidden());
    }
}
