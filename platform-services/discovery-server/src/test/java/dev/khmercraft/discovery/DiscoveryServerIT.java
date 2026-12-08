package dev.khmercraft.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.test.context.TestConstructor;
import org.springframework.http.ResponseEntity;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class DiscoveryServerIT {

    private final TestRestTemplate restTemplate;

    DiscoveryServerIT(TestRestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Test
    void exposesHealthAndEurekaRegistry() {
        ResponseEntity<String> health = restTemplate.getForEntity("/actuator/health", String.class);
        ResponseEntity<String> liveness = restTemplate.getForEntity("/actuator/health/liveness", String.class);
        ResponseEntity<String> readiness = restTemplate.getForEntity("/actuator/health/readiness", String.class);
        ResponseEntity<String> registry = restTemplate.getForEntity("/eureka/apps", String.class);

        assertThat(health.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(health.getBody()).contains("\"status\":\"UP\"");
        assertThat(liveness.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(readiness.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(registry.getStatusCode().is2xxSuccessful()).isTrue();
    }
}
