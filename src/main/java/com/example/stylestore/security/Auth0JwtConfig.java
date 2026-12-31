package com.example.stylestore.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * Configures Auth0 JWT decoding with strict issuer and audience validation,
 * while allowing local/test environments without a real Auth0 tenant to start offline.
 */
@Configuration
public class Auth0JwtConfig {

    private static final String PLACEHOLDER_DOMAIN = "your-tenant.us.auth0.com";

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${auth0.domain:}") String domain,
            @Value("${auth0.audience:https://stylestore-api}") String audience) {
        if (domain == null || domain.isBlank() || PLACEHOLDER_DOMAIN.equalsIgnoreCase(domain.trim())) {
            return token -> {
                throw new JwtException("Auth0 tenant is not configured");
            };
        }
        String normalizedDomain = domain.trim()
                .replaceFirst("^https?://", "")
                .replaceAll("/+$", "");
        String issuerUri = "https://" + normalizedDomain + "/";
        String jwkSetUri = issuerUri + ".well-known/jwks.json";

        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        decoder.setJwtValidator(buildValidator(issuerUri, audience));
        return decoder;
    }

    public static OAuth2TokenValidator<Jwt> buildValidator(String issuerUri, String audience) {
        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(issuerUri);
        OAuth2TokenValidator<Jwt> withAudience = new AudienceValidator(audience);
        return new DelegatingOAuth2TokenValidator<>(withIssuer, withAudience);
    }
}
