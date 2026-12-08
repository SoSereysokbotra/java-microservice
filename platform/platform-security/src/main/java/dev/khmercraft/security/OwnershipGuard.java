package dev.khmercraft.security;

import dev.khmercraft.common.api.error.PlatformException;
import dev.khmercraft.common.domain.ErrorCode;
import java.util.Objects;
import java.util.UUID;

/**
 * Resource-layer ownership checks (A-7): another tenant's resource is reported exactly like a
 * missing one, with a {@code 404} code and the same message, so ownership is never disclosed.
 */
public final class OwnershipGuard {

    private OwnershipGuard() {
    }

    /**
     * Throws {@code notFoundCode} unless {@code owned}.
     *
     * @param notFoundCode a 404 code, for example {@link ErrorCode#ORDER_NOT_FOUND}
     * @param message the message the endpoint uses for a genuinely missing resource
     */
    public static void requireOwned(boolean owned, ErrorCode notFoundCode, String message) {
        requireNotFoundCode(notFoundCode);
        Objects.requireNonNull(message, "message must not be null");
        if (!owned) {
            throw new PlatformException(notFoundCode, message);
        }
    }

    /** Throws {@code notFoundCode} unless {@code ownerId} is the caller's id. */
    public static void requireOwner(UUID ownerId, CurrentUser caller, ErrorCode notFoundCode, String message) {
        Objects.requireNonNull(caller, "caller must not be null");
        requireOwned(caller.id().equals(ownerId), notFoundCode, message);
    }

    private static void requireNotFoundCode(ErrorCode code) {
        Objects.requireNonNull(code, "notFoundCode must not be null");
        if (code.httpStatus() != 404) {
            throw new IllegalArgumentException("Ownership failures must use a 404 code (A-7), got " + code.code());
        }
    }
}
