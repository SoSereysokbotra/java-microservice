package dev.khmercraft.test.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.SignedJWT;
import dev.khmercraft.test.fixture.TestFixtures;
import dev.khmercraft.test.fixture.TestUserRole;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TestJwtFactoryTest {

    @Test
    void mintsVerifiableRs256TokenWithRequiredClaims() throws Exception {
        var user = TestFixtures.user(TestUserRole.SELLER);
        SignedJWT jwt = SignedJWT.parse(TestJwtFactory.token(user));
        JWSVerifier verifier = new RSASSAVerifier(TestJwtFactory.publicJwk());

        assertThat(jwt.getHeader().getAlgorithm().getName()).isEqualTo("RS256");
        assertThat(jwt.verify(verifier)).isTrue();
        assertThat(jwt.getJWTClaimsSet().getSubject()).isEqualTo(user.id().toString());
        assertThat(jwt.getJWTClaimsSet().getStringClaim("role")).isEqualTo("SELLER");
        assertThat(jwt.getJWTClaimsSet().getIntegerClaim("ver")).isZero();
        assertThat(jwt.getJWTClaimsSet().getIssuer()).isEqualTo(TestJwtFactory.ISSUER);
        assertThat(jwt.getJWTClaimsSet().getAudience()).containsExactly(TestJwtFactory.AUDIENCE);
        assertThat(jwt.getJWTClaimsSet().getIssueTime().toInstant()).isBeforeOrEqualTo(Instant.now());
        assertThat(jwt.getJWTClaimsSet().getExpirationTime().toInstant())
                .isAfter(jwt.getJWTClaimsSet().getIssueTime().toInstant());
        assertThat(jwt.getJWTClaimsSet().getJWTID()).isNotBlank();
    }
}
