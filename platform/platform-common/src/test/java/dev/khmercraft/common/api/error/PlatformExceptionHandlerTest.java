package dev.khmercraft.common.api.error;

import static org.assertj.core.api.Assertions.assertThat;

import dev.khmercraft.common.domain.ErrorCode;
import org.junit.jupiter.api.Test;

class PlatformExceptionHandlerTest {

    @Test
    void rendersTypedPlatformExceptionsWithTheSameCodeAndDetails() {
        PlatformExceptionHandler handler = new PlatformExceptionHandler();
        PlatformException exception = new PlatformException(
                ErrorCode.INSUFFICIENT_STOCK, "Only 3 left", java.util.Map.of("available", 3, "requested", 5));

        RenderedError response = handler.handle("/api/v1/orders", exception);

        assertThat(response.status()).isEqualTo(409);
        assertThat(response.body()).containsEntry("code", "INSUFFICIENT_STOCK");
        assertThat(response.body().get("details")).isEqualTo(java.util.Map.of("available", 3, "requested", 5));
    }

    @Test
    void mapsUnhandledExceptionsToSanitizedInternalError() {
        PlatformExceptionHandler handler = new PlatformExceptionHandler();

        RenderedError response = handler.handle("/api/v1/orders", new IllegalStateException("SQL secret"));

        assertThat(response.status()).isEqualTo(500);
        assertThat(response.body()).containsEntry("code", "INTERNAL_ERROR");
        assertThat(response.body()).containsEntry("detail", "Internal server error");
        assertThat(response.body()).doesNotContainKey("stack");
    }

    @Test
    void allowsServiceSpecificExceptionMappings() {
        PlatformExceptionHandler handler = new PlatformExceptionHandler() {
            @Override
            protected ErrorCode mapServiceException(Exception exception) {
                return exception instanceof IllegalArgumentException ? ErrorCode.VALIDATION_ERROR : null;
            }
        };

        RenderedError response = handler.handle("/api/orders", new IllegalArgumentException("Invalid field"));

        assertThat(response.status()).isEqualTo(422);
        assertThat(((java.util.Map<?, ?>) response.body().get("error")).get("code"))
                .isEqualTo("VALIDATION_ERROR");
    }
}
