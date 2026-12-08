package dev.khmercraft.security;

import java.util.OptionalInt;

/**
 * Access-token claim and cookie names (ADR-0004, spec §8.1). These names are part of the
 * contract with auth-service and the Angular client; they are never renamed.
 */
public final class TokenClaims {

    /** User id (UUIDv7). */
    public static final String SUBJECT = "sub";
    /** Single user role, one of the auth-service {@code UserRole} values (spec §19.2). */
    public static final String ROLE = "role";
    /** The user's {@code token_version} at issue time (BR-53). */
    public static final String TOKEN_VERSION = "ver";
    public static final String ISSUER = "iss";
    public static final String AUDIENCE = "aud";
    public static final String ISSUED_AT = "iat";
    public static final String EXPIRES_AT = "exp";
    public static final String TOKEN_ID = "jti";

    /** httpOnly cookie carrying the access token (spec §7.2, C-2). */
    public static final String ACCESS_TOKEN_COOKIE = "khmercraft_access";
    /** httpOnly cookie carrying the opaque refresh token; read only by auth-service. */
    public static final String REFRESH_TOKEN_COOKIE = "khmercraft_refresh";

    private TokenClaims() {
    }

    /**
     * Reads a {@code ver} claim value. Only integral JSON numbers between 0 and
     * {@link Integer#MAX_VALUE} are accepted; strings, fractions and negatives are rejected.
     */
    public static OptionalInt tokenVersion(Object claimValue) {
        if (claimValue instanceof Long || claimValue instanceof Integer
                || claimValue instanceof Short || claimValue instanceof Byte) {
            long value = ((Number) claimValue).longValue();
            if (value >= 0 && value <= Integer.MAX_VALUE) {
                return OptionalInt.of((int) value);
            }
        }
        return OptionalInt.empty();
    }
}
