package dev.khmercraft.observability.logging;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/** Redaction rules applied at the last point before a log event is written. */
public final class RedactionPolicy {

    public static final int MAX_VALUE_LENGTH = 4 * 1024;
    public static final String REDACTED = "[REDACTED]";

    private static final Pattern SENSITIVE_KEY = Pattern.compile(
            "password|token|authorization|cookie|card|account(?:_number)?|secret", Pattern.CASE_INSENSITIVE);
    private static final Pattern KEY_VALUE_SECRET = Pattern.compile(
            "(?i)([\\\"']?(?:password|token|authorization|cookie|card|account(?:_number)?|secret)[\\\"']?\\s*[=:]\\s*[\\\"']?)([^\\\"'\\s,;}&]+)");
    private static final Pattern BEARER_SECRET = Pattern.compile("(?i)(\\bbearer\\s+)\\S+");

    private RedactionPolicy() {}

    public static boolean isSensitiveKey(String key) {
        return key != null && SENSITIVE_KEY.matcher(key.toLowerCase(Locale.ROOT)).find();
    }

    /** Returns a safe scalar value for a field or message. */
    public static String redact(String key, String value) {
        if (value == null) {
            return null;
        }
        if (isSensitiveKey(key) || value.getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_LENGTH) {
            return REDACTED;
        }
        String safe = BEARER_SECRET.matcher(value).replaceAll("$1" + REDACTED);
        safe = KEY_VALUE_SECRET.matcher(safe).replaceAll("$1" + REDACTED);
        return safe.getBytes(StandardCharsets.UTF_8).length > MAX_VALUE_LENGTH ? REDACTED : safe;
    }

}
