package dev.khmercraft.common.api.error;

import dev.khmercraft.common.domain.ErrorCode;
import dev.khmercraft.common.domain.IdGenerator;
import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Renders stable errors in the legacy or RFC 9457 shape based only on request path. */
public final class ErrorResponseRenderer {

    private static final String LEGACY_CONTENT_TYPE = "application/json";
    private static final String PROBLEM_CONTENT_TYPE = "application/problem+json";
    private static final String V1_PREFIX = "/api/v1";
    private static final String INTERNAL_MESSAGE = "Internal server error";

    private final IdGenerator idGenerator;

    public ErrorResponseRenderer() {
        this(new IdGenerator());
    }

    public ErrorResponseRenderer(IdGenerator idGenerator) {
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator must not be null");
    }

    public RenderedError render(String requestPath, ErrorCode errorCode, String message) {
        return render(requestPath, errorCode, message, Map.of());
    }

    public RenderedError render(
            String requestPath, ErrorCode errorCode, String message, Map<String, ?> details) {
        Objects.requireNonNull(requestPath, "requestPath must not be null");
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        Objects.requireNonNull(message, "message must not be null");
        Objects.requireNonNull(details, "details must not be null");

        Map<String, ?> safeDetails = details;
        String safeMessage = message;
        String requestId = null;
        if (errorCode == ErrorCode.INTERNAL_ERROR) {
            safeMessage = INTERNAL_MESSAGE;
            requestId = idGenerator.nextId().toString();
            safeDetails = Map.of("requestId", requestId);
        }

        if (isVersionedPath(requestPath)) {
            return renderProblem(requestPath, errorCode, safeMessage, safeDetails, requestId);
        }
        return renderLegacy(errorCode, safeMessage, safeDetails);
    }

    private static boolean isVersionedPath(String path) {
        return path.equals(V1_PREFIX) || path.startsWith(V1_PREFIX + "/");
    }

    private static RenderedError renderLegacy(ErrorCode errorCode, String message, Map<String, ?> details) {
        Map<String, Object> error = new LinkedHashMap<>();
        error.put("code", errorCode.code());
        error.put("message", message);
        if (!details.isEmpty()) {
            error.put("details", immutableDetails(details));
        }
        return new RenderedError(errorCode.httpStatus(), LEGACY_CONTENT_TYPE, Map.of("error", error));
    }

    private static RenderedError renderProblem(
            String requestPath,
            ErrorCode errorCode,
            String message,
            Map<String, ?> details,
            String requestId) {
        Map<String, Object> problem = new LinkedHashMap<>();
        problem.put("type", "https://khmercraft.com/errors/" + errorCode.code().toLowerCase().replace('_', '-'));
        problem.put("title", titleFor(errorCode));
        problem.put("status", errorCode.httpStatus());
        problem.put("detail", message);
        problem.put("instance", URI.create(requestPath).toString());
        problem.put("code", errorCode.code());
        if (errorCode == ErrorCode.VALIDATION_ERROR && !details.isEmpty()) {
            problem.put("errors", fieldErrors(details));
        } else if (!details.isEmpty()) {
            problem.put("details", immutableDetails(details));
        }
        if (requestId != null) {
            problem.put("requestId", requestId);
        }
        return new RenderedError(errorCode.httpStatus(), PROBLEM_CONTENT_TYPE, problem);
    }

    private static Map<String, Object> immutableDetails(Map<String, ?> details) {
        return Collections.unmodifiableMap(new LinkedHashMap<>(details));
    }

    private static List<Map<String, String>> fieldErrors(Map<String, ?> details) {
        List<Map<String, String>> errors = new ArrayList<>(details.size());
        details.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> errors.add(Map.of("field", entry.getKey(), "message", String.valueOf(entry.getValue()))));
        return List.copyOf(errors);
    }

    private static String titleFor(ErrorCode errorCode) {
        return switch (errorCode) {
            case VALIDATION_ERROR -> "Validation failed";
            case INSUFFICIENT_STOCK -> "Not enough stock";
            case ORDER_NOT_FOUND -> "Order not found";
            case INVALID_CREDENTIALS -> "Unauthorized";
            case RATE_LIMITED -> "Too Many Requests";
            case INTERNAL_ERROR -> "Internal Server Error";
            default -> statusTitle(errorCode.httpStatus());
        };
    }

    private static String statusTitle(int status) {
        return switch (status) {
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 409 -> "Conflict";
            case 413 -> "Content Too Large";
            case 415 -> "Unsupported Media Type";
            case 422 -> "Unprocessable Content";
            case 423 -> "Locked";
            case 429 -> "Too Many Requests";
            case 500 -> "Internal Server Error";
            case 502 -> "Bad Gateway";
            case 503 -> "Service Unavailable";
            default -> throw new IllegalArgumentException("No RFC 9457 title for status " + status);
        };
    }
}
