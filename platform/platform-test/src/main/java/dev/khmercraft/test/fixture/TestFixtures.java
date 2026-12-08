package dev.khmercraft.test.fixture;

import dev.khmercraft.common.domain.IdGenerator;
import java.util.UUID;

/** Builders for valid test identities; service-specific aggregate builders belong with their phase. */
public final class TestFixtures {

    private static final IdGenerator IDS = new IdGenerator();

    private TestFixtures() {}

    public static TestUserFixture buyer() {
        return user(TestUserRole.BUYER);
    }

    public static TestUserFixture seller() {
        return user(TestUserRole.SELLER);
    }

    public static TestUserFixture admin() {
        return user(TestUserRole.ADMIN);
    }

    public static TestUserFixture user(TestUserRole role) {
        return user().role(role).build();
    }

    public static UserBuilder user() {
        return new UserBuilder();
    }

    public static final class UserBuilder {
        private TestUserRole role = TestUserRole.BUYER;
        private UUID id = IDS.nextId();
        private int tokenVersion;

        private UserBuilder() {}

        public UserBuilder role(TestUserRole role) {
            this.role = role;
            return this;
        }

        public UserBuilder id(UUID id) {
            this.id = id;
            return this;
        }

        public UserBuilder tokenVersion(int tokenVersion) {
            this.tokenVersion = tokenVersion;
            return this;
        }

        public TestUserFixture build() {
            return new TestUserFixture(id, role, tokenVersion);
        }
    }
}
