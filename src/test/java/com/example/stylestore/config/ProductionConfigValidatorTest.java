package com.example.stylestore.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("ProductionConfigValidator — Fail-Fast Production Secret & URL Checks")
class ProductionConfigValidatorTest {

    private static final String VALID_DB_URL = "jdbc:mysql://db.internal:3306/style_store_db?useSSL=true&requireSSL=true";
    private static final String VALID_DB_USER = "stylestore_app";
    private static final String VALID_DB_PASS = "prod-db-strong-credential-9912";
    private static final String VALID_JWT = "prod-strong-256-bit-signing-secret-stylestore-2026-xyz";
    private static final String VALID_RZP_ID = "rzp_live_1234567890";
    private static final String VALID_RZP_SECRET = "rzp_live_secret_9876543210";
    private static final String VALID_RZP_WEBHOOK = "whsec_live_abcdef123456";
    private static final String VALID_CORS = "https://stylestore.example.com";
    private static final String VALID_IDEM_SECRET = "prod-strong-256-bit-idempotency-secret-stylestore-2026-xyz";
    private static final String VALID_FRONTEND_URL = "https://shop.stylestore.com";

    @Test
    @DisplayName("Passes when all mandatory production properties are configured securely")
    void passesWithValidProdConfig() {
        ProductionConfigValidator validator = new ProductionConfigValidator(
                VALID_DB_URL, VALID_DB_USER, VALID_DB_PASS, VALID_JWT,
                VALID_RZP_ID, VALID_RZP_SECRET, VALID_RZP_WEBHOOK, VALID_CORS,
                VALID_IDEM_SECRET, VALID_FRONTEND_URL);

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Fails startup when mandatory secrets are missing or placeholder without exposing secret values")
    void failsWhenSecretsMissingOrPlaceholder() {
        String leakedAttempt = "change_me_secret_value_should_not_appear_in_error";
        ProductionConfigValidator validator = new ProductionConfigValidator(
                VALID_DB_URL, VALID_DB_USER, leakedAttempt,
                "stylestore-local-dev-only-jwt-key-do-not-use-in-production-32b",
                "", "", "", "*", "", "");

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_PASSWORD")
                .hasMessageContaining("JWT_SECRET")
                .hasMessageContaining("RAZORPAY_KEY_ID")
                .hasMessageContaining("RAZORPAY_KEY_SECRET")
                .hasMessageContaining("RAZORPAY_WEBHOOK_SECRET")
                .hasMessageContaining("CORS_ALLOWED_ORIGINS")
                .hasMessageContaining("CHECKOUT_IDEMPOTENCY_SECRET")
                .hasMessageContaining("APP_FRONTEND_URL")
                .hasMessageNotContaining(leakedAttempt);
    }

    @Test
    @DisplayName("Rejects missing, blank, short, and dev/test CHECKOUT_IDEMPOTENCY_SECRET")
    void rejectsInvalidIdempotencySecrets() {
        for (String badSecret : new String[]{
                null,
                "   ",
                "short-secret",
                "stylestore-local-dev-only-idempotency-secret-key-32bytes",
                "stylestore-test-only-idempotency-secret-key-32bytes"
        }) {
            ProductionConfigValidator validator = new ProductionConfigValidator(
                    VALID_DB_URL, VALID_DB_USER, VALID_DB_PASS, VALID_JWT,
                    VALID_RZP_ID, VALID_RZP_SECRET, VALID_RZP_WEBHOOK, VALID_CORS,
                    badSecret, VALID_FRONTEND_URL);

            assertThatThrownBy(validator::afterPropertiesSet)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("CHECKOUT_IDEMPOTENCY_SECRET");
        }
    }

    @Test
    @DisplayName("Rejects missing, blank, HTTP, localhost, loopback, and malformed APP_FRONTEND_URL")
    void rejectsInvalidFrontendUrls() {
        for (String badUrl : new String[]{
                null,
                "   ",
                "http://shop.stylestore.com",
                "https://localhost:5173",
                "https://127.0.0.1:5173",
                "https://[::1]:5173",
                "not a valid uri"
        }) {
            ProductionConfigValidator validator = new ProductionConfigValidator(
                    VALID_DB_URL, VALID_DB_USER, VALID_DB_PASS, VALID_JWT,
                    VALID_RZP_ID, VALID_RZP_SECRET, VALID_RZP_WEBHOOK, VALID_CORS,
                    VALID_IDEM_SECRET, badUrl);

            assertThatThrownBy(validator::afterPropertiesSet)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("APP_FRONTEND_URL");
        }
    }

    @Test
    @DisplayName("Rejects missing, blank, and placeholder REDIS_PASSWORD; accepts valid managed/self-hosted Redis")
    void validatesRedisAuth() {
        for (String badRedisPass : new String[]{null, "   ", "change_me_strong_redis_password"}) {
            ProductionConfigValidator validator = new ProductionConfigValidator(
                    VALID_DB_URL, VALID_DB_USER, VALID_DB_PASS, VALID_JWT,
                    VALID_RZP_ID, VALID_RZP_SECRET, VALID_RZP_WEBHOOK, VALID_CORS,
                    VALID_IDEM_SECRET, VALID_FRONTEND_URL, "redis.internal", badRedisPass);

            assertThatThrownBy(validator::afterPropertiesSet)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("REDIS_PASSWORD");
        }

        ProductionConfigValidator validManaged = new ProductionConfigValidator(
                VALID_DB_URL, VALID_DB_USER, VALID_DB_PASS, VALID_JWT,
                VALID_RZP_ID, VALID_RZP_SECRET, VALID_RZP_WEBHOOK, VALID_CORS,
                VALID_IDEM_SECRET, VALID_FRONTEND_URL, "upstash-redis.example.com", "strong-managed-redis-pass");
        assertThatCode(validManaged::afterPropertiesSet).doesNotThrowAnyException();
    }
}
