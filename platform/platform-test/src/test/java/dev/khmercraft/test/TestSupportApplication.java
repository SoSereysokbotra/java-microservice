package dev.khmercraft.test;

import dev.khmercraft.test.integration.TestSupportProbeController;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(TestSupportProbeController.class)
class TestSupportApplication {}
