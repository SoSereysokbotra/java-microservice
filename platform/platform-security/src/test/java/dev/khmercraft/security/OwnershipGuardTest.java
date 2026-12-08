package dev.khmercraft.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.khmercraft.common.api.error.PlatformException;
import dev.khmercraft.common.domain.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** A-7: another tenant's resource is indistinguishable from a missing one. */
class OwnershipGuardTest {

    private final CurrentUser caller = new CurrentUser(UUID.randomUUID(), "BUYER", 0);

    @Test
    void ownerPasses() {
        assertThatCode(() -> OwnershipGuard.requireOwner(caller.id(), caller, ErrorCode.ORDER_NOT_FOUND, "Order not found"))
                .doesNotThrowAnyException();
    }

    @Test
    void otherTenantGetsTheNotFoundCodeAndMessage() {
        assertThatThrownBy(() -> OwnershipGuard.requireOwner(
                        UUID.randomUUID(), caller, ErrorCode.ORDER_NOT_FOUND, "Order not found"))
                .isInstanceOfSatisfying(PlatformException.class, ex -> {
                    assertThat(ex.errorCode()).isEqualTo(ErrorCode.ORDER_NOT_FOUND);
                    assertThat(ex.getMessage()).isEqualTo("Order not found");
                });
    }

    @Test
    void missingOwnerIsNotOwned() {
        assertThatThrownBy(() -> OwnershipGuard.requireOwner(null, caller, ErrorCode.STORE_NOT_FOUND, "Store not found"))
                .isInstanceOf(PlatformException.class);
    }

    @Test
    void refusesNon404Codes() {
        assertThatThrownBy(() -> OwnershipGuard.requireOwned(false, ErrorCode.FORBIDDEN, "nope"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("404");
        assertThatThrownBy(() -> OwnershipGuard.requireOwned(true, ErrorCode.FORBIDDEN, "nope"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
