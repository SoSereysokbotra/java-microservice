package dev.khmercraft.auth.api;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import java.io.IOException;
import java.util.Locale;

/** Applies BR-50's trim + lower-case before validation, so surrounding spaces are not a 422. */
public final class NormalizedEmailDeserializer extends JsonDeserializer<String> {

    @Override
    public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        String value = parser.getValueAsString();
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
