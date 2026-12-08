package dev.khmercraft.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Resolves {@link CurrentUser} from the security context populated by platform-security. */
public final class CurrentUsers {

    private CurrentUsers() {
    }

    /** The caller, or empty for an anonymous request. */
    public static Optional<CurrentUser> current() {
        return from(SecurityContextHolder.getContext().getAuthentication());
    }

    /**
     * The caller; an anonymous request raises an authentication failure, which the security
     * entry point renders as {@code 401}.
     */
    public static CurrentUser required() {
        return current().orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Authentication required"));
    }

    public static Optional<CurrentUser> from(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication && jwtAuthentication.isAuthenticated()) {
            return Optional.of(fromJwt(jwtAuthentication.getToken()));
        }
        return Optional.empty();
    }

    /** Builds the caller from an already verified token; claim shape is enforced at decode time. */
    public static CurrentUser fromJwt(Jwt jwt) {
        int version = TokenClaims.tokenVersion(jwt.getClaim(TokenClaims.TOKEN_VERSION))
                .orElseThrow(() -> new IllegalArgumentException("ver claim is not a non-negative integer"));
        return new CurrentUser(
                UUID.fromString(jwt.getSubject()), jwt.getClaimAsString(TokenClaims.ROLE), version);
    }
}
