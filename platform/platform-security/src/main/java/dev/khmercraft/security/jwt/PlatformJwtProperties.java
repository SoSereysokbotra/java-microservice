package dev.khmercraft.security.jwt;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Access-token verification settings, bound from {@code khmercraft.security.jwt.*}.
 *
 * <p>Every value is security-critical (A-17): there are no defaults, and a missing or blank value
 * fails startup. {@code iss}/{@code aud} differ per environment so a dev token can never verify
 * in production (SECURITY_ARCHITECTURE §8).
 *
 * @param issuer expected {@code iss} (spec Appendix B {@code khmercraft.security.jwt.issuer})
 * @param audience required {@code aud} member (Appendix B {@code khmercraft.security.jwt.audience})
 * @param jwkSetUri auth-service JWKS endpoint serving the RS256 public keys
 */
@ConfigurationProperties(prefix = "khmercraft.security.jwt")
public record PlatformJwtProperties(String issuer, String audience, URI jwkSetUri) {

    public PlatformJwtProperties {
        requireText(issuer, "khmercraft.security.jwt.issuer");
        requireText(audience, "khmercraft.security.jwt.audience");
        if (jwkSetUri == null) {
            throw new IllegalArgumentException("khmercraft.security.jwt.jwk-set-uri must be set");
        }
        String scheme = jwkSetUri.getScheme();
        if (!jwkSetUri.isAbsolute() || !("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme))) {
            throw new IllegalArgumentException("khmercraft.security.jwt.jwk-set-uri must be an absolute http(s) URI");
        }
    }

    private static void requireText(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(property + " must be set");
        }
    }
}
