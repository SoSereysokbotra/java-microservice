package dev.khmercraft.test.fixture;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TestFixturesTest {

    @Test
    void roleFixturesUseUuidV7AndSpecRoles() {
        assertThat(TestFixtures.buyer().id().version()).isEqualTo(7);
        assertThat(TestFixtures.buyer().role()).isEqualTo(TestUserRole.BUYER);
        assertThat(TestFixtures.seller().role()).isEqualTo(TestUserRole.SELLER);
        assertThat(TestFixtures.admin().role()).isEqualTo(TestUserRole.ADMIN);
    }

    @Test
    void builderSupportsAnExplicitTokenVersion() {
        var user = TestFixtures.user().role(TestUserRole.BUYER).tokenVersion(4).build();

        assertThat(user.id().version()).isEqualTo(7);
        assertThat(user.tokenVersion()).isEqualTo(4);
    }
}
