package dev.khmercraft.test.fixture;

import java.util.Objects;
import java.util.UUID;

/** Minimal auth fixture shared before service-owned user aggregates exist. */
public record TestUserFixture(UUID id, TestUserRole role, int tokenVersion) {

    public TestUserFixture {
        Objects.requireNonNull(id, "id must not be null");
        if (id.version() != 7) {
            throw new IllegalArgumentException("id must be a UUIDv7");
        }
        Objects.requireNonNull(role, "role must not be null");
        if (tokenVersion < 0) {
            throw new IllegalArgumentException("tokenVersion must be non-negative");
        }
    }
}
