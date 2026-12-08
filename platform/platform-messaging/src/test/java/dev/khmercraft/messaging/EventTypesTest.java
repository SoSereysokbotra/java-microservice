package dev.khmercraft.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EventTypesTest {

    @ParameterizedTest
    @ValueSource(strings = {"order.placed.v1", "order.status.changed.v1", "email.requested.v1",
            "review.aggregate.updated.v1", "payment.refunded.v2"})
    void acceptsCatalogNames(String type) {
        assertThat(EventTypes.isValid(type)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"order.placed", "OrderPlaced", "order.placed.v0", "order.placed.V1", "order..placed.v1",
            "placed.v1", "order.placed.v1.extra", "order-placed.v1", ""})
    void rejectsOtherShapes(String type) {
        assertThat(EventTypes.isValid(type)).isFalse();
        assertThatThrownBy(() -> EventTypes.versionOf(type)).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"order.placed.v1", "order.placed.v12"})
    void versionIsTheSuffix(String type) {
        assertThat(EventTypes.versionOf(type)).isEqualTo(Integer.parseInt(type.substring(type.lastIndexOf('v') + 1)));
    }
}
