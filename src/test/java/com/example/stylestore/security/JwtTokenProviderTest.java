package com.example.stylestore.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtTokenProvider — Secret Validation & Token Lifecycle")
class JwtTokenProviderTest {

    private static final String STRONG_SECRET = "stylestore-unit-test-strong-256bit-secret-key-2026-alpha";

    @Test
    @DisplayName("Rejects null or blank JWT secret")
    void rejectsBlankSecret() {
        assertThatThrownBy(() -> new JwtTokenProvider(null, 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("non-blank");

        assertThatThrownBy(() -> new JwtTokenProvider("   ", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("non-blank");
    }

    @Test
    @DisplayName("Rejects short secrets (< 32 bytes) without zero-padding")
    void rejectsShortSecret() {
        assertThatThrownBy(() -> new JwtTokenProvider("short-key-under-32-bytes", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");
    }

    @Test
    @DisplayName("Rejects placeholder and retired default secrets")
    void rejectsPlaceholderAndRetiredSecrets() {
        assertThatThrownBy(() -> new JwtTokenProvider("replace-with-64-char-random-hex-or-base64-secret", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("placeholder");

        assertThatThrownBy(() -> new JwtTokenProvider("change_me_to_something_longer_than_32_bytes_please", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("placeholder");

        assertThatThrownBy(() -> new JwtTokenProvider(
                "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970", 3600000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("retired default");
    }

    @Test
    @DisplayName("Generates and validates JWT with strong >= 256-bit secret")
    void generatesAndValidatesWithStrongSecret() {
        JwtTokenProvider provider = new JwtTokenProvider(STRONG_SECRET, 3600000L);

        String token = provider.generateToken(42L, "buyer@stylestore.com", "ROLE_CUSTOMER");

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getEmailFromToken(token)).isEqualTo("buyer@stylestore.com");
        assertThat(provider.getUserIdFromToken(token)).isEqualTo(42L);
    }
}
