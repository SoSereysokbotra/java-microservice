package dev.khmercraft.messaging;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Event wire names: {@code domain.entity.verb.vN}, lower case, past tense (Appendix A, ENGINEERING_STANDARDS §5). */
public final class EventTypes {

    private static final Pattern TYPE = Pattern.compile("^[a-z][a-z0-9]*(?:\\.[a-z][a-z0-9]*)+\\.v([1-9][0-9]{0,3})$");
    private static final int MAX_LENGTH = 120;

    private EventTypes() {
    }

    public static boolean isValid(String type) {
        return type != null && type.length() <= MAX_LENGTH && TYPE.matcher(type).matches();
    }

    /** The {@code N} of the {@code .vN} suffix, which is also the envelope {@code version}. */
    public static int versionOf(String type) {
        Objects.requireNonNull(type, "type must not be null");
        Matcher matcher = TYPE.matcher(type);
        if (type.length() > MAX_LENGTH || !matcher.matches()) {
            throw new IllegalArgumentException("Event type must look like domain.entity.verb.v1: " + type);
        }
        return Integer.parseInt(matcher.group(1));
    }
}
