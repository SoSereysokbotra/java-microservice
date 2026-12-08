package dev.khmercraft.messaging;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.io.IOException;
import java.math.BigDecimal;

/**
 * The one JSON dialect for events, independent of any service's web {@code ObjectMapper}: ISO-8601
 * UTC instants (A-12), money ({@link BigDecimal}) as strings ({@code "84.50"}, Appendix A), unknown
 * fields ignored so additive payload changes never break consumers.
 */
public final class EventJson {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .addModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE)
            .withConfigOverride(BigDecimal.class, override -> override.setFormat(JsonFormat.Value.forShape(JsonFormat.Shape.STRING)))
            .build();

    private EventJson() {
    }

    /** Producer side: payload record → JSON object node. */
    public static ObjectNode toData(Object payload) {
        JsonNode node = MAPPER.valueToTree(payload);
        if (!(node instanceof ObjectNode object)) {
            throw new IllegalArgumentException("Event data must serialize to a JSON object");
        }
        return object;
    }

    public static <T> T convert(JsonNode data, Class<T> type) {
        try {
            return MAPPER.treeToValue(data, type);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Event data does not match " + type.getSimpleName(), ex);
        }
    }

    public static JsonNode readTree(String json) {
        try {
            return MAPPER.readTree(json);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Not valid JSON", ex);
        }
    }

    public static String write(Object value) {
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Cannot serialize " + value.getClass().getSimpleName(), ex);
        }
    }

    public static byte[] writeBytes(EventEnvelope envelope) {
        try {
            return MAPPER.writeValueAsBytes(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Cannot serialize envelope", ex);
        }
    }

    /** Consumer side: raw message body → envelope; any structural problem is {@link MalformedEventException}. */
    public static EventEnvelope readEnvelope(byte[] body) {
        try {
            EventEnvelope envelope = MAPPER.readValue(body, EventEnvelope.class);
            if (envelope == null) {
                throw new MalformedEventException("Empty message body", null);
            }
            return envelope;
        } catch (IOException | IllegalArgumentException | NullPointerException ex) {
            throw new MalformedEventException("Message is not a valid event envelope", ex);
        }
    }
}
