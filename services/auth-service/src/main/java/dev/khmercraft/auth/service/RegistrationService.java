package dev.khmercraft.auth.service;

import dev.khmercraft.auth.api.RegisterRequest;
import dev.khmercraft.auth.domain.EmailVerificationCode;
import dev.khmercraft.auth.domain.User;
import dev.khmercraft.auth.domain.UserRole;
import dev.khmercraft.auth.domain.VerificationCodes;
import dev.khmercraft.auth.repo.EmailVerificationCodeRepository;
import dev.khmercraft.auth.repo.UserRepository;
import dev.khmercraft.common.api.error.PlatformException;
import dev.khmercraft.common.domain.ErrorCode;
import dev.khmercraft.common.domain.IdGenerator;
import dev.khmercraft.messaging.outbox.Outbox;
import dev.khmercraft.messaging.outbox.OutboxMessage;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buyer registration (spec §20.1, §19.3 BR-50/BR-54, §19.8). Creates the unverified BUYER, issues
 * the hashed verification code and appends both events in the same transaction (A-14). No session is
 * started here: {@code verify-email} does that.
 */
@Service
public class RegistrationService {

    private static final String USER_REGISTERED = "user.registered.v1";
    private static final String EMAIL_REQUESTED = "email.requested.v1";
    private static final String VERIFY_EMAIL_TEMPLATE = "verify-email";

    // TODO(decision): no registration request field supplies a locale (§19.5) and users has no locale
    // column yet. Default applied: "en", the documented template default. See open-questions Q-38.
    private static final String DEFAULT_LOCALE = "en";

    private final UserRepository userRepository;
    private final EmailVerificationCodeRepository verificationCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final IdGenerator idGenerator;
    private final Clock clock;
    private final Outbox outbox;

    public RegistrationService(
            UserRepository userRepository,
            EmailVerificationCodeRepository verificationCodeRepository,
            PasswordEncoder passwordEncoder,
            IdGenerator idGenerator,
            Clock clock,
            Outbox outbox) {
        this.userRepository = userRepository;
        this.verificationCodeRepository = verificationCodeRepository;
        this.passwordEncoder = passwordEncoder;
        this.idGenerator = idGenerator;
        this.clock = clock;
        this.outbox = outbox;
    }

    @Transactional
    public Registered register(RegisterRequest request) {
        String name = normalizeName(request.name());
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = normalizePhone(request.phone());
        if (!request.password().equals(request.confirmPassword())) {
            throw validationError("confirmPassword", "Passwords do not match");
        }
        if (userRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw emailInUse();
        }

        UUID userId = idGenerator.nextId();
        User user = User.newAccount(
                userId, name, email, passwordEncoder.encode(request.password()), UserRole.BUYER, phone);
        try {
            // Flush now so a concurrent duplicate surfaces as 409 instead of a late 500.
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailInUse();
        }

        Instant expiresAt = clock.instant().plus(VerificationCodes.TTL);
        String code = VerificationCodes.generate();
        verificationCodeRepository.save(
                EmailVerificationCode.issue(idGenerator.nextId(), userId, VerificationCodes.hash(code), expiresAt));

        outbox.append(new OutboxMessage(
                "user",
                userId,
                USER_REGISTERED,
                new UserRegistered(userId, user.getEmail(), user.getName(), user.getRole().name(), DEFAULT_LOCALE),
                "user:" + userId + ":registered"));
        // TODO(decision): §20.1 documents 503 EMAIL_NOT_CONFIGURED, while delivery is asynchronous
        // through notification-service (P1-T17). Default applied: always append the email request and
        // return 201; revisit the 503 when the consumer ships. See open-questions Q-39.
        outbox.append(new OutboxMessage(
                "user",
                userId,
                EMAIL_REQUESTED,
                new EmailRequested(
                        VERIFY_EMAIL_TEMPLATE,
                        user.getEmail(),
                        DEFAULT_LOCALE,
                        Map.of("name", user.getName(), "code", code, "expiresInMinutes", VerificationCodes.TTL.toMinutes())),
                "user:" + userId + ":email:verify"));

        return new Registered(user.getEmail());
    }

    private static String normalizeName(String raw) {
        String trimmed = raw.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw validationError("name", "Name must be between 2 and 100 characters");
        }
        return trimmed;
    }

    private static String normalizePhone(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static PlatformException validationError(String field, String message) {
        Map<String, String> details = new LinkedHashMap<>();
        details.put(field, message);
        return new PlatformException(ErrorCode.VALIDATION_ERROR, "Validation failed", details);
    }

    private static PlatformException emailInUse() {
        return new PlatformException(ErrorCode.EMAIL_IN_USE, "Email is already registered");
    }

    public record Registered(String email) {
    }

    /** §19.8 payload keys: {@code userId, email, name, role, locale}. */
    public record UserRegistered(UUID userId, String email, String name, String role, String locale) {
    }

    /** §19.8 payload keys: {@code template, to, locale, variables}. */
    public record EmailRequested(String template, String to, String locale, Map<String, Object> variables) {
    }
}
