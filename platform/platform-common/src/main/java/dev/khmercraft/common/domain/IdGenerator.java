package dev.khmercraft.common.domain;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/** Thread-safe, monotonic UUIDv7 generator using the RFC 9562 layout. */
public final class IdGenerator {

    private static final BigInteger RANDOM_MASK = BigInteger.ONE.shiftLeft(74).subtract(BigInteger.ONE);
    private static final long TIMESTAMP_MASK = 0x0000_FFFF_FFFF_FFFFL;
    private static final long RANDOM_B_MASK = 0x3FFF_FFFF_FFFF_FFFFL;

    private final Clock clock;
    private final SecureRandom random;

    private long lastTimestamp = -1;
    private BigInteger lastRandom = BigInteger.ZERO;

    public IdGenerator() {
        this(Clock.systemUTC(), new SecureRandom());
    }

    public IdGenerator(Clock clock) {
        this(clock, new SecureRandom());
    }

    IdGenerator(Clock clock, SecureRandom random) {
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        this.random = Objects.requireNonNull(random, "random must not be null");
    }

    public synchronized UUID nextId() {
        long timestamp = clock.millis();
        if (timestamp < 0 || timestamp > TIMESTAMP_MASK) {
            throw new IllegalStateException("Clock is outside the UUIDv7 timestamp range");
        }

        if (timestamp > lastTimestamp) {
            lastTimestamp = timestamp;
            lastRandom = random74();
        } else if (lastRandom.compareTo(RANDOM_MASK) < 0) {
            lastRandom = lastRandom.add(BigInteger.ONE);
            timestamp = lastTimestamp;
        } else {
            if (lastTimestamp == TIMESTAMP_MASK) {
                throw new IllegalStateException("UUIDv7 timestamp range exhausted");
            }
            timestamp = ++lastTimestamp;
            lastRandom = random74();
        }

        long randA = lastRandom.shiftRight(62).longValue() & 0x0FFFL;
        long randB = lastRandom.longValue() & RANDOM_B_MASK;
        long mostSignificantBits = ((timestamp & TIMESTAMP_MASK) << 16) | 0x7000L | randA;
        long leastSignificantBits = 0x8000_0000_0000_0000L | randB;
        return new UUID(mostSignificantBits, leastSignificantBits);
    }

    private BigInteger random74() {
        byte[] bytes = new byte[10];
        random.nextBytes(bytes);
        return new BigInteger(1, bytes).and(RANDOM_MASK);
    }
}
