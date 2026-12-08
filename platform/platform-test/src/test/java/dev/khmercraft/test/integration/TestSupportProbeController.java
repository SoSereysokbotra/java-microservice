package dev.khmercraft.test.integration;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestSupportProbeController {

    @GetMapping("/test-support/health")
    String health() {
        return "ok";
    }
}
