package dev.khmercraft.security.jwt;

import static dev.khmercraft.security.TestTokens.AUDIENCE;
import static dev.khmercraft.security.TestTokens.ISSUER;
import static dev.khmercraft.security.TestTokens.claims;
import static dev.khmercraft.security.TestTokens.rs256;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import dev.khmercraft.security.CurrentUser;
import dev.khmercraft.security.CurrentUsers;
import dev.khmercraft.security.TestTokens;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/** Spec §12.8 token tests: expired, wrong issuer/audience, {@code alg: none}, tampered payload, plus claim shape. */
class PlatformJwtDecodersTest {

    private static final RSAKey KEY = TestTokens.newKey("current");
    private static final RSAKey OTHER_KEY = TestTokens.newKey("current");

    private final JwtDecoder decoder = decoder();

    private static JwtDecoder decoder() {
        try {
            return PlatformJwtDecoders.fromPublicKey(KEY.toRSAPublicKey(), ISSUER, AUDIENCE);
        } catch (JOSEException ex) {
            throw new IllegalStateException(ex);
        }
    }

    @Test
    void acceptsAValidRs256AccessToken() {
        UUID userId = UUID.randomUUID();
        String token = rs256(KEY, claims("SELLER").subject(userId.toString()).claim("ver", 4).build());

        Jwt jwt = decoder.decode(token);

        assertThat(CurrentUsers.fromJwt(jwt)).isEqualTo(new CurrentUser(userId, "SELLER", 4));
    }

    @Test
    void acceptsTokenWithinClockSkew() {
        Instant now = Instant.now();
        String token = rs256(KEY, claims("BUYER")
                .issueTime(Date.from(now.minus(15, ChronoUnit.MINUTES)))
                .expirationTime(Date.from(now.minusSeconds(30)))
                .build());

        assertThat(decoder.decode(token).getSubject()).isNotBlank();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rejectedTokens")
    void rejects(Supplier<String> token) {
        assertThatThrownBy(() -> decoder.decode(token.get())).isInstanceOf(JwtException.class);
    }

    @Test
    void failureMessagesNameClaimsButNeverEchoValues() {
        String secretLookingSubject = "not-a-uuid-but-sensitive-value";
        String token = rs256(KEY, claims("BUYER").subject(secretLookingSubject).build());

        assertThatThrownBy(() -> decoder.decode(token))
                .isInstanceOf(JwtException.class)
                .hasMessageContaining("sub")
                .hasMessageNotContaining(secretLookingSubject);
    }

    static Stream<Named<Supplier<String>>> rejectedTokens() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        return Stream.of(
                named("expired", () -> rs256(KEY, claims("BUYER")
                        .issueTime(Date.from(now.minus(30, ChronoUnit.MINUTES)))
                        .expirationTime(Date.from(now.minus(5, ChronoUnit.MINUTES))).build())),
                named("not yet valid", () -> rs256(KEY, claims("BUYER")
                        .notBeforeTime(Date.from(now.plus(10, ChronoUnit.MINUTES))).build())),
                named("wrong issuer", () -> rs256(KEY, claims("BUYER").issuer("khmercraft-auth-prod").build())),
                named("missing issuer", () -> rs256(KEY, claims("BUYER").issuer(null).build())),
                named("wrong audience", () -> rs256(KEY, claims("BUYER").audience("khmercraft-admin").build())),
                named("missing audience", () -> rs256(KEY, claims("BUYER").audience((String) null).build())),
                named("missing exp", () -> rs256(KEY, claims("BUYER").expirationTime(null).build())),
                named("missing sub", () -> rs256(KEY, claims("BUYER").subject(null).build())),
                named("legacy ObjectId sub", () -> rs256(KEY, claims("BUYER").subject("65a1b2c3d4e5f6a7b8c9d0e1").build())),
                named("missing role", () -> rs256(KEY, claims("BUYER").claim("role", null).build())),
                named("blank role", () -> rs256(KEY, claims(" ").build())),
                named("numeric role", () -> rs256(KEY, claims("BUYER").claim("role", 1).build())),
                named("missing ver", () -> rs256(KEY, claims("BUYER").claim("ver", null).build())),
                named("negative ver", () -> rs256(KEY, claims("BUYER").claim("ver", -1).build())),
                named("string ver", () -> rs256(KEY, claims("BUYER").claim("ver", "0").build())),
                named("fractional ver", () -> rs256(KEY, claims("BUYER").claim("ver", 1.5).build())),
                named("alg none", () -> TestTokens.unsigned(claims("ADMIN").build())),
                named("HS256 keyed with the RSA public key", () -> TestTokens.hs256WithPublicKey(KEY, claims("ADMIN").build())),
                named("RS512 with the right key", () -> TestTokens.sign(KEY, JWSAlgorithm.RS512, claims("BUYER").build())),
                named("RS256 with another key", () -> rs256(OTHER_KEY, claims("BUYER").build())),
                named("tampered payload", () -> {
                    JWTClaimsSet original = claims("BUYER").build();
                    JWTClaimsSet escalated = new JWTClaimsSet.Builder(original).claim("role", "ADMIN").build();
                    return TestTokens.withTamperedPayload(rs256(KEY, original), escalated);
                }),
                named("garbage", () -> "not-a-jwt"));
    }

    private static Named<Supplier<String>> named(String name, Supplier<String> token) {
        return Named.of(name, token);
    }
}
