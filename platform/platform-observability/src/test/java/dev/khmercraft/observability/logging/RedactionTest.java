package dev.khmercraft.observability.logging;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.LoggingEvent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RedactionTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void sensitiveMdcValuesAndLargePayloadNeverAppearInRenderedLogLine() throws Exception {
        String token = "token-value-must-not-appear";
        String password = "password-value-must-not-appear";
        String account = "account-number-must-not-appear";
        String cookie = "json-cookie-value-must-not-appear";
        String longBase64 = "Q".repeat(RedactionPolicy.MAX_VALUE_LENGTH + 100);

        LoggingEvent event = new LoggingEvent();
        event.setLevel(Level.INFO);
        event.setLoggerName("dev.khmercraft.test");
        event.setTimeStamp(1_700_000_000_000L);
        event.setThreadName("test-thread");
        event.setMessage("request completed password=" + password + " authorization=Bearer " + token
                + " json={\"cookie\":\"" + cookie + "\"}");
        event.setMDCPropertyMap(Map.ofEntries(
                Map.entry("service", "catalog-service"),
                Map.entry("version", "1.0.0"),
                Map.entry("traceId", "trace-123"),
                Map.entry("spanId", "span-456"),
                Map.entry("userId", "user-789"),
                Map.entry("route", "/api/products"),
                Map.entry("status", "200"),
                Map.entry("durationMs", "12"),
                Map.entry("code", "OK"),
                Map.entry("access_token", token),
                Map.entry("password", password),
                Map.entry("account", account),
                Map.entry("account_number", account),
                Map.entry("payload", longBase64)));

        String rendered = new String(new JsonLogEncoder().encode(event), StandardCharsets.UTF_8).trim();
        JsonNode json = objectMapper.readTree(rendered);

        for (String field : List.of(
                "timestamp", "level", "service", "version", "traceId", "spanId", "userId", "route", "status", "durationMs", "code")) {
            assertThat(json.has(field)).as("required log field %s", field).isTrue();
        }
        assertThat(rendered)
                .doesNotContain(token, password, account, cookie, longBase64)
                .contains(RedactionPolicy.REDACTED);
    }
}
