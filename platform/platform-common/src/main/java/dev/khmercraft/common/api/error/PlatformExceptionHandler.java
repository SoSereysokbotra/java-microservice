package dev.khmercraft.common.api.error;

import dev.khmercraft.common.domain.ErrorCode;
import java.util.Map;
import java.util.Objects;

/** Framework-neutral handler base; service web advice adapts its result to HTTP. */
public class PlatformExceptionHandler {

    private final ErrorResponseRenderer renderer;

    public PlatformExceptionHandler() {
        this(new ErrorResponseRenderer());
    }

    public PlatformExceptionHandler(ErrorResponseRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer must not be null");
    }

    public final RenderedError handle(String requestPath, Exception exception) {
        Objects.requireNonNull(exception, "exception must not be null");
        if (exception instanceof PlatformException platformException) {
            return renderer.render(
                    requestPath,
                    platformException.errorCode(),
                    platformException.getMessage(),
                    platformException.details());
        }

        ErrorCode serviceCode = mapServiceException(exception);
        if (serviceCode != null) {
            String message = serviceMessage(exception);
            return renderer.render(
                    requestPath,
                    serviceCode,
                    message == null ? serviceCode.code() : message,
                    serviceDetails(exception));
        }
        return renderer.render(requestPath, ErrorCode.INTERNAL_ERROR, "Unexpected error", Map.of());
    }

    /** Services may map an explicit service exception to a stable platform code. */
    protected ErrorCode mapServiceException(Exception exception) {
        return null;
    }

    /** Services override this only when a mapped exception has a safe client message. */
    protected String serviceMessage(Exception exception) {
        return exception.getMessage();
    }

    /** Services override this only to attach documented, safe response details. */
    protected Map<String, ?> serviceDetails(Exception exception) {
        return Map.of();
    }
}
