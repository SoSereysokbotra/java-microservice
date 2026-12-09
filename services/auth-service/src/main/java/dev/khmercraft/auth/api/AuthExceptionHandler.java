package dev.khmercraft.auth.api;

import dev.khmercraft.common.api.error.PlatformException;
import dev.khmercraft.common.api.error.PlatformExceptionHandler;
import dev.khmercraft.common.api.error.RenderedError;
import dev.khmercraft.common.domain.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;

/**
 * Renders every auth failure through the platform's dual envelope (ADR-0019). Bean Validation and
 * unreadable/strict JSON bodies become {@code 422 VALIDATION_ERROR}; domain failures carry their
 * stable code from {@link ErrorCode}.
 */
@RestControllerAdvice
public class AuthExceptionHandler {

    private final PlatformExceptionHandler handler = new PlatformExceptionHandler();

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handle(Exception exception, HttpServletRequest request) {
        RenderedError rendered = handler.handle(request.getRequestURI(), translate(exception));
        return ResponseEntity.status(rendered.status())
                .contentType(MediaType.parseMediaType(rendered.contentType()))
                .body(rendered.body());
    }

    private static Exception translate(Exception exception) {
        if (exception instanceof MethodArgumentNotValidException validationException) {
            Map<String, String> details = new LinkedHashMap<>();
            for (FieldError error : validationException.getBindingResult().getFieldErrors()) {
                details.putIfAbsent(error.getField(), error.getDefaultMessage());
            }
            return new PlatformException(ErrorCode.VALIDATION_ERROR, "Validation failed", details);
        }
        if (exception instanceof HttpMessageNotReadableException) {
            // Malformed JSON or an unknown field: the legacy schema is strict (spec §19.5).
            return new PlatformException(ErrorCode.VALIDATION_ERROR, "Malformed request body");
        }
        return exception;
    }
}
