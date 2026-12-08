package dev.khmercraft.security.jwt;

import dev.khmercraft.security.TokenClaims;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Enforces the access-token claim shape from ADR-0004 / spec §8.1: {@code exp} present,
 * {@code aud} contains the configured audience, {@code sub} is a UUID, {@code role} is a
 * non-blank string, {@code ver} is a non-negative integer. Signature, issuer and time window are
 * checked by the other validators composed in {@link PlatformJwtDecoders}.
 *
 * <p>Failure descriptions name claims only, never claim values (A-16).
 */
public final class AccessTokenClaimsValidator implements OAuth2TokenValidator<Jwt> {

    private static final Pattern UUID_PATTERN =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private final String audience;

    public AccessTokenClaimsValidator(String audience) {
        this.audience = Objects.requireNonNull(audience, "audience must not be null");
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        List<String> invalid = new ArrayList<>();
        if (jwt.getExpiresAt() == null) {
            invalid.add(TokenClaims.EXPIRES_AT);
        }
        List<String> audiences = jwt.getAudience();
        if (audiences == null || !audiences.contains(audience)) {
            invalid.add(TokenClaims.AUDIENCE);
        }
        String subject = jwt.getSubject();
        if (subject == null || !UUID_PATTERN.matcher(subject).matches()) {
            invalid.add(TokenClaims.SUBJECT);
        }
        if (!(jwt.getClaims().get(TokenClaims.ROLE) instanceof String role) || role.isBlank()) {
            invalid.add(TokenClaims.ROLE);
        }
        if (TokenClaims.tokenVersion(jwt.getClaims().get(TokenClaims.TOKEN_VERSION)).isEmpty()) {
            invalid.add(TokenClaims.TOKEN_VERSION);
        }
        if (invalid.isEmpty()) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error(
                OAuth2ErrorCodes.INVALID_TOKEN, "Invalid access token claims: " + String.join(", ", invalid), null));
    }
}
