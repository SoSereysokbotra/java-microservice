package dev.khmercraft.gateway.config;

import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;

@Configuration
@EnableConfigurationProperties(GatewayJwtProperties.class)
public class GatewayJwtConfiguration {

    @Bean
    @ConditionalOnProperty(prefix = "khmercraft.gateway.jwt", name = "enabled", havingValue = "true")
    ReactiveJwtDecoder gatewayJwtDecoder(GatewayJwtProperties properties) {
        if (isBlank(properties.getJwkSetUri()) || isBlank(properties.getIssuer()) || isBlank(properties.getAudience())) {
            throw new IllegalStateException(
                    "Gateway JWT pre-check requires khmercraft.gateway.jwt.jwk-set-uri, issuer and audience");
        }
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder.withJwkSetUri(properties.getJwkSetUri())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(jwtValidator(properties));
        return decoder;
    }

    private OAuth2TokenValidator<Jwt> jwtValidator(GatewayJwtProperties properties) {
        OAuth2TokenValidator<Jwt> issuer = JwtValidators.createDefaultWithIssuer(properties.getIssuer());
        OAuth2TokenValidator<Jwt> claims = jwt -> {
            String subject = jwt.getSubject();
            String role = jwt.getClaimAsString("role");
            Object version = jwt.getClaims().get("ver");
            boolean validSubject;
            try {
                UUID.fromString(subject);
                validSubject = true;
            } catch (RuntimeException exception) {
                validSubject = false;
            }
            boolean validVersion = version instanceof Number number && number.longValue() >= 0;
            boolean valid = validSubject
                    && role != null
                    && !role.isBlank()
                    && jwt.getAudience().contains(properties.getAudience())
                    && validVersion;
            return valid
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        };
        return jwt -> {
            OAuth2TokenValidatorResult issuerResult = issuer.validate(jwt);
            return issuerResult.hasErrors() ? issuerResult : claims.validate(jwt);
        };
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
