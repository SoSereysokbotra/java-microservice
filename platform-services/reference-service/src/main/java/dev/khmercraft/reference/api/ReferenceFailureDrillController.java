package dev.khmercraft.reference.api;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Synthetic failure endpoint used only for the G0 alert-fire drill. It is not a product endpoint and
 * is registered only when {@code khmercraft.reference.fail-drill-enabled=true} (reference profile).
 */
@RestController
@RequestMapping("/reference")
@ConditionalOnProperty(name = "khmercraft.reference.fail-drill-enabled", havingValue = "true")
public class ReferenceFailureDrillController {

    @PostMapping("/fail-drill")
    public void failDrill() {
        throw new IllegalStateException("Deliberate 500 for the G0 alert-fire drill");
    }
}
