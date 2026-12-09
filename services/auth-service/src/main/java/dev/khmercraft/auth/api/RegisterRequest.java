package dev.khmercraft.auth.api;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Buyer registration body (spec §20.1, §19.5). Extra fields are rejected because the legacy
 * schema is strict; {@code spring.jackson.deserialization.fail-on-unknown-properties} enforces it.
 *
 * <p>The email is trimmed and lower-cased while binding so Bean Validation checks the value that
 * BR-50 stores. Name and phone are trimmed in the service, where the post-trim length is checked.
 */
public record RegisterRequest(
        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,
        @NotBlank(message = "Email is required")
        @Size(max = 254, message = "Email must be at most 254 characters")
        @Email(message = "Email must be a valid address")
        @JsonDeserialize(using = NormalizedEmailDeserializer.class)
        String email,
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 72, message = "Password must be between 8 and 72 characters")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9]).*$",
                message = "Password must contain a lowercase letter, an uppercase letter and a digit")
        String password,
        @NotBlank(message = "Password confirmation is required")
        String confirmPassword,
        @Size(min = 8, max = 30, message = "Phone must be between 8 and 30 characters")
        String phone) {
}
