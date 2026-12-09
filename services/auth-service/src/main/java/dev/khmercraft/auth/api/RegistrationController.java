package dev.khmercraft.auth.api;

import dev.khmercraft.auth.service.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Legacy and versioned registration prefixes share one handler (spec §20.1, C-1). */
@RestController
@RequestMapping({"/auth", "/api/auth", "/api/v1/auth"})
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    /** Returns {@code 201 {message,email}} and starts no session (§19.6). */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        RegistrationService.Registered registered = registrationService.register(request);
        return new RegisterResponse(
                "Registration successful. Please check your email to verify your account.",
                registered.email());
    }

    public record RegisterResponse(String message, String email) {
    }
}
