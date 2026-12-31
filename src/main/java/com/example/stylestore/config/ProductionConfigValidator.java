package com.example.stylestore.config;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Fail-fast startup validator for the {@code prod} profile.
 * Ensures mandatory database, JWT, Razorpay, and CORS configuration is present
 * and non-placeholder without ever logging or exposing secret values.
 */
@Component
@Profile("prod")
public class ProductionConfigValidator implements InitializingBean {

    private static final int MIN_JWT_SECRET_BYTES = 32;
    private static final String RETIRED_JWT_SECRET =
            "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970";

    private final String dbUrl;
    private final String dbUsername;
    private final String dbPassword;
    private final String jwtSecret;
    private final String razorpayKeyId;
    private final String razorpayKeySecret;
    private final String razorpayWebhookSecret;
    private final String corsAllowedOrigins;
    private final String checkoutIdempotencySecret;
    private final String frontendUrl;
    private final String redisHost;
    private final String redisPassword;

    @org.springframework.beans.factory.annotation.Autowired
    public ProductionConfigValidator(
            @Value("${spring.datasource.url:}") String dbUrl,
            @Value("${spring.datasource.username:}") String dbUsername,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${app.payments.razorpay.key-id:}") String razorpayKeyId,
            @Value("${app.payments.razorpay.key-secret:}") String razorpayKeySecret,
            @Value("${app.payments.razorpay.webhook-secret:}") String razorpayWebhookSecret,
            @Value("${app.cors.allowed-origins:}") String corsAllowedOrigins,
            @Value("${app.checkout.idempotency-secret:}") String checkoutIdempotencySecret,
            @Value("${app.frontend.url:}") String frontendUrl,
            @Value("${spring.data.redis.host:}") String redisHost,
            @Value("${spring.data.redis.password:}") String redisPassword) {
        this.dbUrl = dbUrl;
        this.dbUsername = dbUsername;
        this.dbPassword = dbPassword;
        this.jwtSecret = jwtSecret;
        this.razorpayKeyId = razorpayKeyId;
        this.razorpayKeySecret = razorpayKeySecret;
        this.razorpayWebhookSecret = razorpayWebhookSecret;
        this.corsAllowedOrigins = corsAllowedOrigins;
        this.checkoutIdempotencySecret = checkoutIdempotencySecret;
        this.frontendUrl = frontendUrl;
        this.redisHost = redisHost;
        this.redisPassword = redisPassword;
    }

    public ProductionConfigValidator(
            String dbUrl,
            String dbUsername,
            String dbPassword,
            String jwtSecret,
            String razorpayKeyId,
            String razorpayKeySecret,
            String razorpayWebhookSecret,
            String corsAllowedOrigins,
            String checkoutIdempotencySecret,
            String frontendUrl) {
        this(dbUrl, dbUsername, dbPassword, jwtSecret, razorpayKeyId, razorpayKeySecret,
                razorpayWebhookSecret, corsAllowedOrigins, checkoutIdempotencySecret, frontendUrl,
                "redis.internal", "prod-strong-redis-password-2026");
    }

    public ProductionConfigValidator(
            String dbUrl,
            String dbUsername,
            String dbPassword,
            String jwtSecret,
            String razorpayKeyId,
            String razorpayKeySecret,
            String razorpayWebhookSecret,
            String corsAllowedOrigins) {
        this(dbUrl, dbUsername, dbPassword, jwtSecret, razorpayKeyId, razorpayKeySecret,
                razorpayWebhookSecret, corsAllowedOrigins,
                "prod-strong-256-bit-idempotency-secret-stylestore-2026-xyz",
                "https://stylestore.example.com");
    }

    @Override
    public void afterPropertiesSet() {
        List<String> errors = new ArrayList<>();

        if (isBlank(dbUrl) || dbUrl.contains("${")) {
            errors.add("DB_HOST / spring.datasource.url must be configured");
        }
        if (isBlank(dbUsername)) {
            errors.add("DB_USERNAME must be configured");
        }
        if (isBlank(dbPassword) || isPlaceholder(dbPassword) || "stylestore_root_pass".equals(dbPassword.trim())) {
            errors.add("DB_PASSWORD must be configured with a non-default secret");
        }

        if (isBlank(jwtSecret) || isPlaceholder(jwtSecret) || RETIRED_JWT_SECRET.equalsIgnoreCase(jwtSecret.trim())) {
            errors.add("JWT_SECRET must be configured with a strong non-placeholder secret");
        } else if (jwtSecret.trim().getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            errors.add("JWT_SECRET must be at least 32 bytes (256 bits)");
        } else if (jwtSecret.contains("dev-only") || jwtSecret.contains("test-only") || jwtSecret.contains("it-only")) {
            errors.add("JWT_SECRET must not use a dev/test signing key in production");
        }

        if (isBlank(razorpayKeyId) || isPlaceholder(razorpayKeyId)) {
            errors.add("RAZORPAY_KEY_ID must be configured");
        }
        if (isBlank(razorpayKeySecret) || isPlaceholder(razorpayKeySecret)) {
            errors.add("RAZORPAY_KEY_SECRET must be configured");
        }
        if (isBlank(razorpayWebhookSecret) || isPlaceholder(razorpayWebhookSecret)) {
            errors.add("RAZORPAY_WEBHOOK_SECRET must be configured");
        }

        if (isBlank(corsAllowedOrigins)) {
            errors.add("CORS_ALLOWED_ORIGINS must be configured");
        } else {
            for (String origin : corsAllowedOrigins.split(",")) {
                if ("*".equals(origin.trim())) {
                    errors.add("CORS_ALLOWED_ORIGINS must not contain wildcard '*'");
                    break;
                }
            }
        }

        if (isBlank(checkoutIdempotencySecret) || isPlaceholder(checkoutIdempotencySecret)) {
            errors.add("CHECKOUT_IDEMPOTENCY_SECRET must be configured with a strong non-placeholder secret");
        } else if (checkoutIdempotencySecret.trim().getBytes(StandardCharsets.UTF_8).length < MIN_JWT_SECRET_BYTES) {
            errors.add("CHECKOUT_IDEMPOTENCY_SECRET must be at least 32 bytes (256 bits)");
        } else if (checkoutIdempotencySecret.contains("dev-only")
                || checkoutIdempotencySecret.contains("test-only")
                || checkoutIdempotencySecret.contains("it-only")) {
            errors.add("CHECKOUT_IDEMPOTENCY_SECRET must not use a dev/test secret in production");
        }

        validateFrontendUrl(errors);

        if (isBlank(redisHost)) {
            errors.add("REDIS_HOST must be configured in production");
        }
        if (isBlank(redisPassword) || isPlaceholder(redisPassword)) {
            errors.add("REDIS_PASSWORD must be configured with a non-placeholder secret in production");
        }

        if (!errors.isEmpty()) {
            throw new IllegalStateException("Invalid production configuration: " + String.join("; ", errors));
        }
    }

    private void validateFrontendUrl(List<String> errors) {
        if (isBlank(frontendUrl) || isPlaceholder(frontendUrl)) {
            errors.add("APP_FRONTEND_URL must be configured with a valid HTTPS URL");
            return;
        }
        try {
            URI uri = URI.create(frontendUrl.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (!"https".equalsIgnoreCase(scheme) || isBlank(host)) {
                errors.add("APP_FRONTEND_URL must use https:// with a valid host in production");
                return;
            }
            String lowerHost = host.toLowerCase();
            if ("localhost".equals(lowerHost)
                    || "127.0.0.1".equals(lowerHost)
                    || "::1".equals(lowerHost)
                    || "[::1]".equals(lowerHost)
                    || lowerHost.endsWith(".local")
                    || lowerHost.contains("yourdomain.com")) {
                errors.add("APP_FRONTEND_URL must not use localhost, loopback, or placeholder hosts in production");
            }
        } catch (IllegalArgumentException e) {
            errors.add("APP_FRONTEND_URL must be a valid URI");
        }
    }

    private static boolean isBlank(String val) {
        return val == null || val.isBlank();
    }

    private static boolean isPlaceholder(String val) {
        String lower = val.trim().toLowerCase();
        return lower.contains("replace-with")
                || lower.contains("change-me")
                || lower.contains("change_me")
                || lower.equals("changeme")
                || lower.equals("secret");
    }
}
