package dev.khmercraft.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.Test;

/** A-17: security-critical settings have no defaults and fail fast. */
class PlatformJwtPropertiesTest {

    private static final URI JWKS = URI.create("http://auth-service:9000/.well-known/jwks.json");

    @Test
    void acceptsCompleteSettings() {
        PlatformJwtProperties properties = new PlatformJwtProperties("khmercraft-auth", "khmercraft-web", JWKS);

        assertThat(properties.jwkSetUri()).isEqualTo(JWKS);
    }

    @Test
    void rejectsMissingIssuer() {
        assertThatThrownBy(() -> new PlatformJwtProperties(null, "khmercraft-web", JWKS))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("khmercraft.security.jwt.issuer");
    }

    @Test
    void rejectsBlankAudience() {
        assertThatThrownBy(() -> new PlatformJwtProperties("khmercraft-auth", "  ", JWKS))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("khmercraft.security.jwt.audience");
    }

    @Test
    void rejectsMissingJwkSetUri() {
        assertThatThrownBy(() -> new PlatformJwtProperties("khmercraft-auth", "khmercraft-web", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("khmercraft.security.jwt.jwk-set-uri");
    }

    @Test
    void rejectsRelativeOrNonHttpJwkSetUri() {
        assertThatThrownBy(() -> new PlatformJwtProperties("khmercraft-auth", "khmercraft-web", URI.create("/jwks.json")))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PlatformJwtProperties(
                        "khmercraft-auth", "khmercraft-web", URI.create("file:///etc/jwks.json")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
