package dev.khmercraft.test.archsample.api;

import dev.khmercraft.test.archsample.service.ProbeService;

public class ProbeController {
    private final ProbeService service;

    public ProbeController(ProbeService service) {
        this.service = service;
    }

    public String probe() {
        return service.probe();
    }
}
