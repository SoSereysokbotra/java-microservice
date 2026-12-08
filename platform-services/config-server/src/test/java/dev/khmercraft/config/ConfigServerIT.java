package dev.khmercraft.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestConstructor;
import com.fasterxml.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class ConfigServerIT {

    private static final Path TEMPORARY_REPOSITORIES = createConfigRepository();
    private static final Path CONFIG_REPOSITORY = TEMPORARY_REPOSITORIES.resolve("work");

    private final TestRestTemplate restTemplate;

    ConfigServerIT(TestRestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @DynamicPropertySource
    static void configRepository(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.config.server.git.uri", () -> CONFIG_REPOSITORY.toUri().toString());
        registry.add("spring.cloud.config.server.git.search-paths", () -> ".");
        registry.add("spring.cloud.config.server.git.default-label", () -> "main");
        registry.add("spring.cloud.config.server.git.clone-on-start", () -> true);
    }

    @Test
    void servesApplicationConfigurationFromGitAndReportsHealth() {
        ResponseEntity<JsonNode> config = restTemplate.getForEntity("/probe/default", JsonNode.class);
        ResponseEntity<JsonNode> health = restTemplate.getForEntity("/actuator/health", JsonNode.class);
        ResponseEntity<JsonNode> liveness = restTemplate.getForEntity("/actuator/health/liveness", JsonNode.class);
        ResponseEntity<JsonNode> readiness = restTemplate.getForEntity("/actuator/health/readiness", JsonNode.class);

        assertThat(config.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(config.getBody().path("propertySources").get(0).path("source").path("probe.marker").asText())
                .isEqualTo("served-from-git");
        assertThat(health.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(health.getBody().path("status").asText()).isEqualTo("UP");
        assertThat(liveness.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(readiness.getStatusCode().is2xxSuccessful()).isTrue();
    }

    @AfterAll
    static void removeTemporaryRepository() throws IOException {
        try (var paths = Files.walk(TEMPORARY_REPOSITORIES)) {
            paths.forEach(path -> path.toFile().deleteOnExit());
        }
    }

    private static Path createConfigRepository() {
        try {
            Path root = Files.createTempDirectory("khmercraft-config-repositories-");
            Path remote = root.resolve("remote.git");
            Path workingCopy = root.resolve("work");
            runGit(root, "init", "--bare", "--initial-branch=main", remote.toString());
            runGit(root, "clone", remote.toString(), workingCopy.toString());
            Files.writeString(workingCopy.resolve("probe.yml"), "probe:\n  marker: served-from-git\n");
            runGit(workingCopy, "add", "probe.yml");
            runGit(workingCopy, "-c", "user.name=KhmerCraft Tests", "-c", "user.email=tests@example.invalid", "commit",
                    "-m", "Add test configuration");
            runGit(workingCopy, "push", "--set-upstream", "origin", "main");
            return root;
        } catch (IOException exception) {
            throw new IllegalStateException("Could not create temporary Config Server Git repository", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Could not create temporary Config Server Git repository", exception);
        }
    }

    private static void runGit(Path directory, String... arguments) throws IOException, InterruptedException {
        var command = new java.util.ArrayList<String>();
        command.add("git");
        command.addAll(java.util.List.of(arguments));
        Process process = new ProcessBuilder(command).directory(directory.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes());
        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new IllegalStateException("Git test fixture command failed: " + output);
        }
    }
}
