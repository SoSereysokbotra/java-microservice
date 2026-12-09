package dev.khmercraft.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.khmercraft.test.AbstractIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;

class AuthSchemaIT extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationsCreateTheAuthTablesAndThePlatformOutbox() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'auth'",
                String.class);

        assertThat(tables).contains(
                "users",
                "refresh_tokens",
                "password_reset_tokens",
                "email_verification_codes",
                "oauth_accounts",
                "user_addresses",
                "wishlist_items",
                "outbox_events",
                "idempotency_keys",
                "processed_events");
    }

    @Test
    void emailUniquenessIsCaseInsensitive() {
        insertUser("Case.Sensitive@Example.dev");

        assertThatThrownBy(() -> insertUser("case.sensitive@example.dev"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void unknownRoleIsRejectedByTheCheckConstraint() {
        assertThatThrownBy(() -> jdbcTemplate.update(
                        "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                        UUID.randomUUID(),
                        "Owner",
                        "owner@example.dev",
                        "hash",
                        "OWNER"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void onlyOneDefaultAddressPerUser() {
        UUID userId = UUID.randomUUID();
        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                userId, "Dara", "dara@example.dev", "hash", "BUYER");
        insertAddress(userId, true);

        assertThatThrownBy(() -> insertAddress(userId, true)).isInstanceOf(DataAccessException.class);
        insertAddress(userId, false);
    }

    private void insertUser(String email) {
        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), "Dara", email, "hash", "BUYER");
    }

    private void insertAddress(UUID userId, boolean isDefault) {
        jdbcTemplate.update("""
                INSERT INTO user_addresses
                    (id, user_id, full_name, phone, province, city, address, is_default)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(), userId, "Dara", "012345678", "Phnom Penh", "Chamkarmon",
                "Street 1", isDefault);
    }
}
