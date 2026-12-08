package dev.khmercraft.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Spec Appendix A envelope: field names, order, formats and malformed-input handling. */
class EventEnvelopeTest {

    private static final UUID ID = UUID.fromString("01937b3c-7d2e-7c3a-9a1f-2b4c6d8e0f12");
    private static final UUID ORDER_ID = UUID.fromString("01937b3c-0000-7000-8000-000000000001");
    private static final String TRACEPARENT = "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01";

    record Line(UUID productId, int quantity, BigDecimal unitPrice) {
    }

    record OrderPlaced(UUID orderId, String currency, BigDecimal total, List<Line> lines) {
    }

    private static EventEnvelope sample() {
        OrderPlaced data = new OrderPlaced(ORDER_ID, "USD", new BigDecimal("84.50"),
                List.of(new Line(UUID.fromString("019378aa-0000-7000-8000-000000000002"), 2, new BigDecimal("25.00"))));
        return new EventEnvelope(ID, "order.placed.v1", "order-service", "order/" + ORDER_ID,
                Instant.parse("2026-12-06T09:15:22.431Z"), TRACEPARENT, "order:" + ORDER_ID + ":placed", 1,
                EventJson.toData(data));
    }

    @Test
    void serializesTheAppendixAShape() {
        JsonNode json = EventJson.readTree(new String(EventJson.writeBytes(sample()), StandardCharsets.UTF_8));

        assertThat(json.fieldNames()).toIterable().containsExactly(
                "id", "type", "source", "subject", "time", "traceparent", "idempotencyKey", "version", "data");
        assertThat(json.get("id").asText()).isEqualTo(ID.toString());
        assertThat(json.get("time").asText()).isEqualTo("2026-12-06T09:15:22.431Z");
        assertThat(json.get("version").asInt()).isEqualTo(1);
        assertThat(json.get("data").get("total").isTextual()).isTrue();
        assertThat(json.get("data").get("total").asText()).isEqualTo("84.50");
        assertThat(json.get("data").get("lines").get(0).get("unitPrice").asText()).isEqualTo("25.00");
    }

    @Test
    void roundTripsAndMapsDataToThePayloadRecord() {
        EventEnvelope original = sample();

        EventEnvelope read = EventJson.readEnvelope(EventJson.writeBytes(original));

        assertThat(read).isEqualTo(original);
        OrderPlaced payload = read.dataAs(OrderPlaced.class);
        assertThat(payload.total()).isEqualByComparingTo("84.50");
        assertThat(payload.lines()).hasSize(1);
    }

    @Test
    void omitsAbsentOptionalFields() {
        EventEnvelope untraced = new EventEnvelope(ID, "order.placed.v1", "order-service", "order/" + ORDER_ID,
                Instant.parse("2026-12-06T09:15:22.431Z"), null, null, 1, EventJson.toData(new OrderPlaced(ORDER_ID, "USD", BigDecimal.ONE, List.of())));

        JsonNode json = EventJson.readTree(new String(EventJson.writeBytes(untraced), StandardCharsets.UTF_8));

        assertThat(json.has("traceparent")).isFalse();
        assertThat(json.has("idempotencyKey")).isFalse();
    }

    @Test
    void ignoresUnknownEnvelopeAndDataFields() {
        String json = """
                {"id":"%s","type":"order.placed.v1","source":"order-service","subject":"order/%s",
                 "time":"2026-12-06T09:15:22.431Z","version":1,"futureField":true,
                 "data":{"orderId":"%s","currency":"USD","total":"1.00","lines":[],"futureFact":"x"}}
                """.formatted(ID, ORDER_ID, ORDER_ID);

        EventEnvelope read = EventJson.readEnvelope(json.getBytes(StandardCharsets.UTF_8));

        assertThat(read.dataAs(OrderPlaced.class).orderId()).isEqualTo(ORDER_ID);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "not json",
            "[]",
            "null",
            // missing id
            "{\"type\":\"order.placed.v1\",\"source\":\"s\",\"subject\":\"order/1\","
                    + "\"time\":\"2026-12-06T09:15:22Z\",\"version\":1,\"data\":{}}",
            // version does not match the .vN suffix
            "{\"id\":\"01937b3c-7d2e-7c3a-9a1f-2b4c6d8e0f12\",\"type\":\"order.placed.v1\",\"source\":\"s\","
                    + "\"subject\":\"order/1\",\"time\":\"2026-12-06T09:15:22Z\",\"version\":2,\"data\":{}}",
            // command-style / unversioned type
            "{\"id\":\"01937b3c-7d2e-7c3a-9a1f-2b4c6d8e0f12\",\"type\":\"PlaceOrder\",\"source\":\"s\","
                    + "\"subject\":\"order/1\",\"time\":\"2026-12-06T09:15:22Z\",\"version\":1,\"data\":{}}",
            // data is not an object
            "{\"id\":\"01937b3c-7d2e-7c3a-9a1f-2b4c6d8e0f12\",\"type\":\"order.placed.v1\",\"source\":\"s\","
                    + "\"subject\":\"order/1\",\"time\":\"2026-12-06T09:15:22Z\",\"version\":1,\"data\":[]}",
            // malformed traceparent
            "{\"id\":\"01937b3c-7d2e-7c3a-9a1f-2b4c6d8e0f12\",\"type\":\"order.placed.v1\","
                    + "\"source\":\"s\",\"subject\":\"order/1\",\"time\":\"2026-12-06T09:15:22Z\","
                    + "\"traceparent\":\"abc\",\"version\":1,\"data\":{}}"
    })
    void rejectsMalformedEnvelopes(String body) {
        assertThatThrownBy(() -> EventJson.readEnvelope(body.getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(MalformedEventException.class);
    }

    @Test
    void traceparentFollowsW3cVersion00() {
        assertThat(Traceparent.isValid(TRACEPARENT)).isTrue();
        assertThat(Traceparent.of("4bf92f3577b34da6a3ce929d0e0e4736", "00f067aa0ba902b7", false))
                .endsWith("-00");
        assertThat(Traceparent.isValid("00-00000000000000000000000000000000-00f067aa0ba902b7-01")).isFalse();
        assertThat(Traceparent.isValid("01-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01")).isFalse();
    }
}
