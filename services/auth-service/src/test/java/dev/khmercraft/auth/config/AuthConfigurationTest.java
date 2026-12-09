package dev.khmercraft.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthConfigurationTest {

    private final PasswordEncoder encoder = new AuthConfiguration().passwordEncoder();

    @Test
    void bcryptCostIsTwelve() {
        String hash = encoder.encode("Correct#Horse1");

        assertThat(hash).startsWith("$2");
        assertThat(hash.split("\\$")[2]).isEqualTo("12");
        assertThat(encoder.matches("Correct#Horse1", hash)).isTrue();
        assertThat(encoder.matches("wrong-password", hash)).isFalse();
    }
}
