package dev.khmercraft.security.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates a presented access token; never rejects the request itself.
 *
 * <p>A valid token populates the security context. A missing, expired, forged or otherwise
 * unverifiable token leaves the request anonymous: public routes still answer, and routes that
 * need a caller ({@link dev.khmercraft.security.RequireRole}, {@link dev.khmercraft.security.CurrentUser})
 * answer {@code 401}. This is the "permissive while no auth service exists" behaviour of P0-T5,
 * which also keeps legacy-issued {@code khmercraft_access} cookies from breaking guest browsing
 * during the strangler migration.
 */
// TODO(decision): whether an invalid token on a public route stays anonymous after P1 or becomes
// a 401. Default applied: stays anonymous; protected routes return 401. See open-questions.md Q-27.
public final class PermissiveAccessTokenFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(PermissiveAccessTokenFilter.class);

    private final AuthenticationManager authenticationManager;
    private final AccessTokenResolver tokenResolver;
    private final SecurityContextHolderStrategy contextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextRepository contextRepository = new RequestAttributeSecurityContextRepository();

    public PermissiveAccessTokenFilter(AuthenticationManager authenticationManager, AccessTokenResolver tokenResolver) {
        this.authenticationManager = Objects.requireNonNull(authenticationManager, "authenticationManager must not be null");
        this.tokenResolver = Objects.requireNonNull(tokenResolver, "tokenResolver must not be null");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Optional<String> token = tokenResolver.resolve(request);
        if (token.isPresent()) {
            try {
                Authentication authentication =
                        authenticationManager.authenticate(new BearerTokenAuthenticationToken(token.get()));
                SecurityContext context = contextHolderStrategy.createEmptyContext();
                context.setAuthentication(authentication);
                contextHolderStrategy.setContext(context);
                contextRepository.saveContext(context, request, response);
            } catch (AuthenticationException ex) {
                contextHolderStrategy.clearContext();
                // Exception type only: messages can echo token fragments (A-16).
                log.debug("Access token not accepted ({}); continuing as anonymous", ex.getClass().getSimpleName());
            }
        }
        chain.doFilter(request, response);
    }
}
