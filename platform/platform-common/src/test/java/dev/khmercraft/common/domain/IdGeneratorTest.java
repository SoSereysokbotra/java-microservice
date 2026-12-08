package dev.khmercraft.common.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class IdGeneratorTest {

    private static final Instant FIXED_TIME = Instant.parse("2026-12-07T10:15:30.123Z");

    @Test
    void createsUuidV7WithCorrectVersionVariantAndTimestamp() {
        UUID id = generatorAt(FIXED_TIME).nextId();

        assertThat(id.version()).isEqualTo(7);
        assertThat(id.variant()).isEqualTo(2);
        assertThat(id.getMostSignificantBits() >>> 16).isEqualTo(FIXED_TIME.toEpochMilli());
    }

    @Test
    void idsIncreaseMonotonicallyWithinTheSameMillisecond() {
        IdGenerator generator = generatorAt(FIXED_TIME);
        List<String> ids = new ArrayList<>();
        for (int index = 0; index < 500; index++) {
            ids.add(generator.nextId().toString());
        }

        for (int index = 1; index < ids.size(); index++) {
            assertThat(ids.get(index)).isGreaterThan(ids.get(index - 1));
        }
    }

    @Test
    void remainsMonotonicWhenTheClockMovesBackwards() {
        MutableClock clock = new MutableClock(FIXED_TIME);
        IdGenerator generator = new IdGenerator(clock);
        UUID first = generator.nextId();
        clock.setInstant(FIXED_TIME.minusMillis(10));
        UUID second = generator.nextId();

        assertThat(second.toString()).isGreaterThan(first.toString());
        assertThat(second.getMostSignificantBits() >>> 16)
                .isEqualTo(first.getMostSignificantBits() >>> 16);
    }

    private static IdGenerator generatorAt(Instant instant) {
        return new IdGenerator(Clock.fixed(instant, ZoneOffset.UTC));
    }

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        private void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instant;
        }
    }
}
