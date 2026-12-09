package dev.khmercraft.auth.domain;

/** Spec 19.2: account status. Deletion is not a status; suspended accounts cannot authenticate. */
public enum UserStatus {
    ACTIVE,
    SUSPENDED
}
