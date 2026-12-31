package com.example.stylestore.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GuestOrderTokenService — 256-bit Token Generation, Hashing & Constant-Time Verification")
class GuestOrderTokenServiceTest {

    @Test
    @DisplayName("Generates unique >= 32-byte cryptographically random tokens")
    void generatesUnique32ByteTokens() {
        Set<String> tokens = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            String token = GuestOrderTokenService.generateRawToken();
            byte[] decoded = Base64.getUrlDecoder().decode(token);
            assertThat(decoded.length).isGreaterThanOrEqualTo(32);
            tokens.add(token);
        }
        assertThat(tokens).hasSize(50);
    }

    @Test
    @DisplayName("Hashes token to 64-char SHA-256 hex and verifies in constant time")
    void hashesAndMatchesToken() {
        String raw = GuestOrderTokenService.generateRawToken();
        String hash = GuestOrderTokenService.hashToken(raw);

        assertThat(hash).hasSize(64).matches("^[0-9a-f]{64}$");
        assertThat(hash).isNotEqualTo(raw);
        assertThat(GuestOrderTokenService.matches(raw, hash)).isTrue();
        assertThat(GuestOrderTokenService.matches(raw + "x", hash)).isFalse();
        assertThat(GuestOrderTokenService.matches(null, hash)).isFalse();
        assertThat(GuestOrderTokenService.matches(raw, null)).isFalse();
    }
}
