package dev.khmercraft.security.config;

import dev.khmercraft.security.RequireRole;
import dev.khmercraft.security.jwt.PlatformJwtAuthenticationConverter;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.AuthenticationTrustResolver;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

/**
 * Grants a {@link RequireRole}-annotated invocation when the caller holds one of the listed roles.
 * Method-level annotations override type-level ones. Fails closed: a missing or empty annotation,
 * an anonymous caller, or an unauthenticated token is a denial.
 */
final class RequireRoleAuthorizationManager implements AuthorizationManager<MethodInvocation> {

    private static final AuthorizationDecision DENY = new AuthorizationDecision(false);
    private static final AuthorizationDecision GRANT = new AuthorizationDecision(true);

    private final AuthenticationTrustResolver trustResolver = new AuthenticationTrustResolverImpl();

    @Override
    public AuthorizationDecision check(Supplier<Authentication> authentication, MethodInvocation invocation) {
        RequireRole requireRole = findAnnotation(invocation);
        if (requireRole == null || requireRole.value().length == 0) {
            return DENY;
        }
        Authentication caller = authentication.get();
        if (caller == null || !caller.isAuthenticated() || trustResolver.isAnonymous(caller)) {
            return DENY;
        }
        Set<String> accepted = Arrays.stream(requireRole.value())
                .map(role -> PlatformJwtAuthenticationConverter.ROLE_AUTHORITY_PREFIX + role)
                .collect(Collectors.toUnmodifiableSet());
        boolean granted = caller.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(accepted::contains);
        return granted ? GRANT : DENY;
    }

    private static RequireRole findAnnotation(MethodInvocation invocation) {
        Method method = invocation.getMethod();
        Class<?> targetClass = invocation.getThis() != null
                ? AopUtils.getTargetClass(invocation.getThis())
                : method.getDeclaringClass();
        Method specificMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        RequireRole onMethod = AnnotatedElementUtils.findMergedAnnotation(specificMethod, RequireRole.class);
        if (onMethod != null) {
            return onMethod;
        }
        return AnnotatedElementUtils.findMergedAnnotation(targetClass, RequireRole.class);
    }
}
