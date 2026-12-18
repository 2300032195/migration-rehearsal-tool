package com.example.rehearsal.api;

import com.example.rehearsal.domain.RunRepository;
import com.example.rehearsal.domain.RunStatus;
import com.example.rehearsal.engine.RehearsalEngine;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** After a crash, runs would stay QUEUED/RUNNING forever and sandbox schemas would remain. */
@Component
public class StartupCleanup implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(StartupCleanup.class);
    private final RunRepository runs;
    private final RehearsalEngine engine;

    public StartupCleanup(RunRepository runs, RehearsalEngine engine) {
        this.runs = runs;
        this.engine = engine;
    }

    @Override
    public void run(ApplicationArguments args) {
        runs.findByStatusIn(List.of(RunStatus.QUEUED, RunStatus.RUNNING)).forEach(r -> {
            r.setStatus(RunStatus.FAILED);
            r.setErrorMessage("Application stopped before the rehearsal finished");
            runs.save(r);
        });
        try {
            engine.cleanLeftovers();
        } catch (Exception e) {
            log.warn("Could not remove leftover sandbox schemas: {}", e.getMessage());
        }
    }
}
