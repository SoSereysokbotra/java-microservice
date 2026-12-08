package dev.khmercraft.security.jwt;

import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.util.Objects;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestTemplate;

/**
 * The only way platform services build a {@link JwtDecoder}. Every decoder accepts RS256
 * signatures only (ADR-0004): {@code alg: none}, HMAC "algorithm confusion" and any other
 * algorithm are rejected before claims are considered. Every decoder applies
 * {@link #accessTokenValidator(String, String)}.
 */
public final class PlatformJwtDecoders {

    /** JWKS fetch timeouts; an unreachable auth-service must not pin request threads. */
    static final Duration JWKS_CONNECT_TIMEOUT = Duration.ofSeconds(2);
    static final Duration JWKS_READ_TIMEOUT = Duration.ofSeconds(3);

    private PlatformJwtDecoders() {
    }

    /** Production decoder: RS256 keys fetched (and cached) from the auth-service JWKS endpoint. */
    public static JwtDecoder fromJwkSetUri(PlatformJwtProperties properties) {
        Objects.requireNonNull(properties, "properties must not be null");
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(JWKS_CONNECT_TIMEOUT);
        requestFactory.setReadTimeout(JWKS_READ_TIMEOUT);
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri().toString())
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .restOperations(new RestTemplate(requestFactory))
                .build();
        decoder.setJwtValidator(accessTokenValidator(properties.issuer(), properties.audience()));
        return decoder;
    }

    /** Decoder for a single known RS256 public key, with the same pinning and validation. */
    public static JwtDecoder fromPublicKey(RSAPublicKey publicKey, String issuer, String audience) {
        Objects.requireNonNull(publicKey, "publicKey must not be null");
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(publicKey)
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(accessTokenValidator(issuer, audience));
        return decoder;
    }

    /** {@code exp}/{@code nbf} window (60 s skew), exact {@code iss}, and the access-token claim shape. */
    public static OAuth2TokenValidator<Jwt> accessTokenValidator(String issuer, String audience) {
        Objects.requireNonNull(issuer, "issuer must not be null");
        Objects.requireNonNull(audience, "audience must not be null");
        return new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtIssuerValidator(issuer),
                new AccessTokenClaimsValidator(audience));
    }
}
