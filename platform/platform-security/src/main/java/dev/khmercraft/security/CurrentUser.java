package dev.khmercraft.security;

import java.util.Objects;
import java.util.UUID;

/**
 * The authenticated caller, derived only from a verified access token (A-10). Declare it as a
 * controller method parameter to require authentication; obtain it elsewhere via
 * {@link CurrentUsers}.
 *
 * @param id user id from {@code sub}
 * @param role user role from {@code role}
 * @param tokenVersion {@code token_version} from {@code ver}; compared with the user's current
 *     version by auth-aware services from P1 (AUTH-9, BR-53)
 */
public record CurrentUser(UUID id, String role, int tokenVersion) {

    public CurrentUser {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(role, "role must not be null");
        if (role.isBlank()) {
            throw new IllegalArgumentException("role must not be blank");
        }
        if (tokenVersion < 0) {
            throw new IllegalArgumentException("tokenVersion must not be negative");
        }
    }

    public boolean hasRole(String candidate) {
        return role.equals(candidate);
    }
}
