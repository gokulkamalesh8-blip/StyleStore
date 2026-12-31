package com.example.stylestore.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Auth0JwtConfig & AudienceValidator — Issuer & Audience Checks")
class Auth0JwtValidatorTest {

    private static final String ISSUER = "https://stylestore-prod.us.auth0.com/";
    private static final String AUDIENCE = "https://stylestore-api";

    private final OAuth2TokenValidator<Jwt> validator = Auth0JwtConfig.buildValidator(ISSUER, AUDIENCE);

    @Test
    @DisplayName("Accepts JWT with matching issuer and expected audience")
    void acceptsValidIssuerAndAudience() {
        Jwt jwt = buildJwt(ISSUER, List.of(AUDIENCE));
        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isFalse();
    }

    @Test
    @DisplayName("Rejects JWT with wrong issuer")
    void rejectsWrongIssuer() {
        Jwt jwt = buildJwt("https://evil-tenant.us.auth0.com/", List.of(AUDIENCE));
        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    @DisplayName("Rejects JWT with missing audience")
    void rejectsMissingAudience() {
        Jwt jwt = buildJwt(ISSUER, null);
        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    @DisplayName("Rejects JWT with incorrect audience")
    void rejectsIncorrectAudience() {
        Jwt jwt = buildJwt(ISSUER, List.of("https://other-api.example.com"));
        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    @DisplayName("Rejects expired JWT")
    void rejectsExpiredJwt() {
        Instant now = Instant.now();
        Jwt jwt = Jwt.withTokenValue("mock-jwt-token")
                .header("alg", "RS256")
                .issuer(ISSUER)
                .subject("auth0|user-123")
                .issuedAt(now.minusSeconds(600))
                .expiresAt(now.minusSeconds(300))
                .claim("aud", List.of(AUDIENCE))
                .build();
        OAuth2TokenValidatorResult result = validator.validate(jwt);
        assertThat(result.hasErrors()).isTrue();
    }

    @Test
    @DisplayName("Rejects JWT signed with a different RSA private key")
    void rejectsInvalidJwtSignature() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair expectedKp = kpg.generateKeyPair();
        KeyPair wrongKp = kpg.generateKeyPair();

        JwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) expectedKp.getPublic()).build();
        String signedWithWrongKey = createSignedJwt(wrongKp.getPrivate(), ISSUER, AUDIENCE);

        assertThatThrownBy(() -> decoder.decode(signedWithWrongKey))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Rejects malformed JWT string")
    void rejectsMalformedJwtString() throws Exception {
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();

        JwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) kp.getPublic()).build();

        assertThatThrownBy(() -> decoder.decode("not.a.valid.jwt"))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Placeholder/blank Auth0 domain creates offline stub JwtDecoder that rejects tokens")
    void placeholderDomainCreatesOfflineRejectingDecoder() {
        Auth0JwtConfig config = new Auth0JwtConfig();
        JwtDecoder decoder = config.jwtDecoder("your-tenant.us.auth0.com", AUDIENCE);

        assertThatThrownBy(() -> decoder.decode("eyJhbGciOiJSUzI1NiJ9.eyJzdWIiOiIxIn0.sig"))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("not configured");
    }

    private static Jwt buildJwt(String issuer, List<String> audiences) {
        Instant now = Instant.now();
        Jwt.Builder builder = Jwt.withTokenValue("mock-jwt-token")
                .header("alg", "RS256")
                .issuer(issuer)
                .subject("auth0|user-123")
                .issuedAt(now.minusSeconds(10))
                .expiresAt(now.plusSeconds(300));
        if (audiences != null) {
            builder.claim("aud", audiences);
        }
        return builder.claims(c -> c.putAll(Map.of())).build();
    }

    private static String createSignedJwt(PrivateKey privateKey, String issuer, String audience) throws Exception {
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String header = encoder.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        long exp = Instant.now().plusSeconds(300).getEpochSecond();
        String payloadJson = String.format(
                "{\"iss\":\"%s\",\"sub\":\"auth0|user-123\",\"aud\":[\"%s\"],\"exp\":%d}",
                issuer, audience, exp
        );
        String payload = encoder.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = header + "." + payload;

        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(privateKey);
        signature.update(signingInput.getBytes(StandardCharsets.UTF_8));
        String sig = encoder.encodeToString(signature.sign());
        return signingInput + "." + sig;
    }
}
