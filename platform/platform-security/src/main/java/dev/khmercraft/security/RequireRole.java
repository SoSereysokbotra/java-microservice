package dev.khmercraft.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Route-layer authorisation (SECURITY_ARCHITECTURE §3, layer 1). The caller must hold at least
 * one of the listed roles: anonymous callers get {@code 401}, authenticated callers with another
 * role get {@code 403}. Ownership (layer 2, {@code 404}) is still the application service's job,
 * via {@link OwnershipGuard}.
 *
 * <p>Placed on a type, it applies to every method; a method-level annotation overrides it. Role
 * names are the bare {@code role} claim values, for example {@code "SELLER"}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface RequireRole {

    /** Accepted roles; must not be empty (an empty list denies everyone). */
    String[] value();
}
