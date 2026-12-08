package dev.khmercraft.messaging;

import java.util.Optional;
import java.util.regex.Pattern;

/** W3C trace-context {@code traceparent} (version 00), as carried in the envelope and the AMQP header. */
public final class Traceparent {

    /** AMQP header name; listener observation continues the trace from it. */
    public static final String HEADER = "traceparent";

    private static final Pattern FORMAT = Pattern.compile("^00-(?!0{32})[0-9a-f]{32}-(?!0{16})[0-9a-f]{16}-[0-9a-f]{2}$");

    private Traceparent() {
    }

    public static boolean isValid(String value) {
        return value != null && FORMAT.matcher(value).matches();
    }

    public static String of(String traceId, String spanId, boolean sampled) {
        String value = "00-" + traceId + "-" + spanId + (sampled ? "-01" : "-00");
        if (!isValid(value)) {
            throw new IllegalArgumentException("Not a W3C trace/span id pair");
        }
        return value;
    }

    /** Source of the current request's trace context; empty when the service is not traced. */
    @FunctionalInterface
    public interface Provider {

        Optional<String> current();

        static Provider none() {
            return Optional::empty;
        }
    }
}
