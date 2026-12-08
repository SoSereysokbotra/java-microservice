package dev.khmercraft.test.security;

import com.nimbusds.jose.JOSEException;
import dev.khmercraft.security.jwt.PlatformJwtDecoders;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Uses the in-memory fixture key while preserving the production RS256 and claim validators. */
@TestConfiguration(proxyBeanMethods = false)
public class TestJwtConfiguration {

    @Bean
    @Primary
    JwtDecoder testJwtDecoder() throws JOSEException {
        return PlatformJwtDecoders.fromPublicKey(
                TestJwtFactory.publicJwk().toRSAPublicKey(), TestJwtFactory.ISSUER, TestJwtFactory.AUDIENCE);
    }
}
