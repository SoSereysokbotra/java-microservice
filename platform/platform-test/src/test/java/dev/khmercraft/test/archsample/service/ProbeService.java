package dev.khmercraft.test.archsample.service;

import dev.khmercraft.test.archsample.domain.Probe;
import dev.khmercraft.test.archsample.repo.ProbeRepository;
import org.springframework.transaction.annotation.Transactional;

public class ProbeService {
    private final ProbeRepository repository;

    public ProbeService(ProbeRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String probe() {
        return new Probe(repository.read()).value();
    }
}
