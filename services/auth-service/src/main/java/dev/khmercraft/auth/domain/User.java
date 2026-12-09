package dev.khmercraft.auth.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * Identity aggregate. Emails are stored as supplied and compared case-insensitively by the
 * {@code ux_users_email} functional index (BR-50).
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    @Column(name = "legacy_id", length = 24)
    private String legacyId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(length = 30)
    private String phone;

    @Column(name = "telegram_id", length = 64)
    private String telegramId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion;

    @Column(name = "failed_login_attempts", nullable = false)
    private int failedLoginAttempts;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
        // for JPA
    }

    private User(UUID id, String name, String email, String passwordHash, UserRole role, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
        this.role = role;
        this.status = UserStatus.ACTIVE;
        this.emailVerified = false;
        this.tokenVersion = 0;
        this.failedLoginAttempts = 0;
    }

    /** Creates a new unverified account. Caller supplies the UUIDv7 id (A-11). */
    public static User newAccount(
            UUID id, String name, String email, String passwordHash, UserRole role) {
        return newAccount(id, name, email, passwordHash, role, null);
    }

    /** As {@link #newAccount(UUID, String, String, String, UserRole)}, with the optional phone. */
    public static User newAccount(
            UUID id, String name, String email, String passwordHash, UserRole role, String phone) {
        return new User(id, name, email, passwordHash, role, phone);
    }

    public void markEmailVerified() {
        this.emailVerified = true;
    }

    /**
     * Invalidates every previously issued access token (BR-53). The current session is preserved by
     * the caller re-issuing a token after the change.
     */
    public void bumpTokenVersion() {
        this.tokenVersion++;
    }

    /** BR-51: lock the account until the given instant after repeated failed logins. */
    public void lockUntil(Instant until) {
        this.lockedUntil = until;
    }

    public boolean isLockedAt(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getLegacyId() {
        return legacyId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getPhone() {
        return phone;
    }

    public String getTelegramId() {
        return telegramId;
    }

    public UserRole getRole() {
        return role;
    }

    public UserStatus getStatus() {
        return status;
    }

    public boolean isEmailVerified() {
        return emailVerified;
    }

    public int getTokenVersion() {
        return tokenVersion;
    }

    public int getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
