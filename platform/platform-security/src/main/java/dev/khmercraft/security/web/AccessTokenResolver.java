package dev.khmercraft.security.web;

import dev.khmercraft.security.TokenClaims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import org.springframework.http.HttpHeaders;

/**
 * Finds the access token on a request: an {@code Authorization: Bearer} header first, then the
 * {@code khmercraft_access} cookie (SECURITY_ARCHITECTURE §2).
 */
public final class AccessTokenResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    public Optional<String> resolve(HttpServletRequest request) {
        // TODO(decision): header vs cookie precedence when both are sent is undocumented.
        // Default applied: the explicit Authorization header wins. See open-questions.md Q-29.
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.regionMatches(true, 0, BEARER_PREFIX, 0, BEARER_PREFIX.length())) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            if (!token.isEmpty()) {
                return Optional.of(token);
            }
        }
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (TokenClaims.ACCESS_TOKEN_COOKIE.equals(cookie.getName())
                        && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                    return Optional.of(cookie.getValue().trim());
                }
            }
        }
        return Optional.empty();
    }
}
