package dev.khmercraft.test.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.MountableFile;

@Testcontainers
class SchemaIsolationIT {

    private static final Map<String, String> SERVICE_PASSWORDS = servicePasswords();

    @Container
    private static final PostgreSQLContainer<?> POSTGRES = createPostgres();

    @Test
    void bootstrapCreatesIsolatedServiceSchemasAndRoles() throws Exception {
        Path bootstrapScript = findWorkspaceRoot().resolve("deploy/compose/postgres/10-service-schemas.sql");
        assertThat(Files.isRegularFile(bootstrapScript)).as("PostgreSQL bootstrap script").isTrue();
        POSTGRES.copyFileToContainer(MountableFile.forHostPath(bootstrapScript), "/tmp/10-service-schemas.sql");

        var bootstrapResult = POSTGRES.execInContainer(
                "psql",
                "-v",
                "ON_ERROR_STOP=1",
                "-U",
                POSTGRES.getUsername(),
                "-d",
                POSTGRES.getDatabaseName(),
                "-f",
                "/tmp/10-service-schemas.sql");
        assertThat(bootstrapResult.getExitCode())
                .as("bootstrap stderr: %s", bootstrapResult.getStderr())
                .isZero();

        try (Connection admin = adminConnection(); Statement statement = admin.createStatement()) {
            try (ResultSet result = statement.executeQuery(
                    "SELECT count(*) FROM pg_namespace WHERE nspname IN "
                            + "('api_gateway','discovery_server','config_server','auth','catalog','store','cart','order',"
                            + "'payment','media','review','payout','promotion','pos','support','notification','analytics','admin','share')")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(19);
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT count(*) FROM pg_roles WHERE left(rolname, 4) = 'svc_' AND rolname <> 'svc_reference_service'")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(19);
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT count(*) FROM pg_roles WHERE rolname = 'svc_reference_service' AND rolconnlimit = 4")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(1);
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT count(*) FROM pg_namespace WHERE nspname = 'reference_service'")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(1);
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT extname FROM pg_extension WHERE extname = 'pg_trgm'")) {
                assertThat(result.next()).isTrue();
            }
            try (ResultSet result = statement.executeQuery(
                    "SELECT rolconnlimit FROM pg_roles WHERE rolname = 'svc_auth'")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getInt(1)).isEqualTo(4);
            }
        }

        try (Connection catalog = serviceConnection("DB_CATALOG_PASSWORD", "svc_catalog");
                Statement statement = catalog.createStatement()) {
            statement.execute("CREATE TABLE catalog.schema_isolation_probe (id INTEGER PRIMARY KEY)");
            statement.execute("INSERT INTO catalog.schema_isolation_probe (id) VALUES (1)");
        }

        try (Connection auth = serviceConnection("DB_AUTH_PASSWORD", "svc_auth");
                Statement statement = auth.createStatement()) {
            statement.execute("CREATE TABLE auth.schema_isolation_probe (id INTEGER PRIMARY KEY)");
            try (ResultSet result = statement.executeQuery("SELECT current_schema()")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("auth");
            }
        }

        assertThatThrownBy(() -> {
                    try (Connection auth = serviceConnection("DB_AUTH_PASSWORD", "svc_auth");
                            Statement statement = auth.createStatement()) {
                        statement.executeQuery("SELECT id FROM catalog.schema_isolation_probe");
                    }
                })
                .isInstanceOf(SQLException.class)
                .hasMessageContaining("permission denied for schema catalog");
    }

    private static PostgreSQLContainer<?> createPostgres() {
        PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:17-alpine")
                .withDatabaseName("khmercraft")
                .withUsername("bootstrap")
                .withPassword(UUID.randomUUID().toString());
        SERVICE_PASSWORDS.forEach(container::withEnv);
        return container;
    }

    private static Map<String, String> servicePasswords() {
        Map<String, String> passwords = new LinkedHashMap<>();
        for (String environmentName : new String[] {
            "DB_API_GATEWAY_PASSWORD",
            "DB_DISCOVERY_SERVER_PASSWORD",
            "DB_CONFIG_SERVER_PASSWORD",
            "DB_AUTH_PASSWORD",
            "DB_CATALOG_PASSWORD",
            "DB_STORE_PASSWORD",
            "DB_CART_PASSWORD",
            "DB_ORDER_PASSWORD",
            "DB_PAYMENT_PASSWORD",
            "DB_MEDIA_PASSWORD",
            "DB_REVIEW_PASSWORD",
            "DB_PAYOUT_PASSWORD",
            "DB_PROMOTION_PASSWORD",
            "DB_POS_PASSWORD",
            "DB_SUPPORT_PASSWORD",
            "DB_NOTIFICATION_PASSWORD",
            "DB_ANALYTICS_PASSWORD",
            "DB_ADMIN_PASSWORD",
            "DB_SHARE_PASSWORD",
            "DB_REFERENCE_PASSWORD"
        }) {
            passwords.put(environmentName, UUID.randomUUID().toString());
        }
        return Map.copyOf(passwords);
    }

    private static Path findWorkspaceRoot() throws Exception {
        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("deploy/compose/docker-compose.dev.yml"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("Could not locate the workspace root from the test working directory");
    }

    private static Connection adminConnection() throws SQLException {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    private static Connection serviceConnection(String passwordName, String role) throws SQLException {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), role, SERVICE_PASSWORDS.get(passwordName));
    }
}
