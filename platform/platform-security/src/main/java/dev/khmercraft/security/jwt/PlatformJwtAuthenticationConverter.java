package dev.khmercraft.security.jwt;

import dev.khmercraft.security.TokenClaims;
import java.util.List;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Maps a verified access token to an authentication whose name is {@code sub} and whose single
 * authority is {@code ROLE_<role>}. Authorities come only from the token, never the request (A-10).
 */
public final class PlatformJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String ROLE_AUTHORITY_PREFIX = "ROLE_";

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String role = jwt.getClaimAsString(TokenClaims.ROLE);
        return new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority(ROLE_AUTHORITY_PREFIX + role)), jwt.getSubject());
    }
}
