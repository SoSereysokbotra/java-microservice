package dev.khmercraft.common.api.error;

import dev.khmercraft.common.domain.ErrorCode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Typed application failure carrying one stable platform error code. */
public final class PlatformException extends RuntimeException {

    private final ErrorCode errorCode;
    private final Map<String, ?> details;

    public PlatformException(ErrorCode errorCode, String message) {
        this(errorCode, message, Map.of());
    }

    public PlatformException(ErrorCode errorCode, String message, Map<String, ?> details) {
        super(Objects.requireNonNull(message, "message must not be null"));
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
        Objects.requireNonNull(details, "details must not be null");
        this.details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
    }

    public ErrorCode errorCode() {
        return errorCode;
    }

    public Map<String, ?> details() {
        return details;
    }
}
