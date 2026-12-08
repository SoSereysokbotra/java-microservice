package dev.khmercraft.observability.logging;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.IThrowableProxy;
import ch.qos.logback.core.encoder.EncoderBase;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Logback encoder that emits one redacted JSON object per line. */
public final class JsonLogEncoder extends EncoderBase<ILoggingEvent> {

    private static final String[] REQUIRED_FIELDS = {
        "service", "version", "traceId", "spanId", "userId", "route", "status", "durationMs", "code"
    };

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public byte[] encode(ILoggingEvent event) {
        Map<String, String> mdc = event.getMDCPropertyMap() == null ? Map.of() : event.getMDCPropertyMap();
        Map<String, Object> line = new LinkedHashMap<>();
        line.put("timestamp", Instant.ofEpochMilli(event.getTimeStamp()).toString());
        line.put("level", event.getLevel().toString());
        for (String field : REQUIRED_FIELDS) {
            String value = mdc.get(field);
            line.put(field, RedactionPolicy.redact(field, value));
        }
        line.put("logger", event.getLoggerName());
        line.put("thread", event.getThreadName());
        line.put("message", RedactionPolicy.redact("message", event.getFormattedMessage()));

        Map<String, Object> safeContext = new LinkedHashMap<>();
        mdc.forEach((key, value) -> safeContext.put(key, RedactionPolicy.redact(key, value)));
        line.put("context", safeContext);

        IThrowableProxy throwable = event.getThrowableProxy();
        if (throwable != null) {
            Map<String, String> exception = new LinkedHashMap<>();
            exception.put("type", throwable.getClassName());
            exception.put("message", RedactionPolicy.redact("exception", throwable.getMessage()));
            line.put("exception", exception);
        }

        try {
            return (objectMapper.writeValueAsString(line) + "\n").getBytes(StandardCharsets.UTF_8);
        } catch (JsonProcessingException ignored) {
            return ("{\"timestamp\":\"" + Instant.ofEpochMilli(event.getTimeStamp())
                            + "\",\"level\":\"" + event.getLevel() + "\",\"message\":\"[ENCODING_FAILED]\"}\n")
                    .getBytes(StandardCharsets.UTF_8);
        }
    }

    @Override
    public byte[] headerBytes() {
        return new byte[0];
    }

    @Override
    public byte[] footerBytes() {
        return new byte[0];
    }
}
