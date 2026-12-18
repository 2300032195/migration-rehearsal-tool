package com.example.rehearsal.config;

import com.example.rehearsal.engine.EngineSettings;
import com.example.rehearsal.engine.RehearsalEngine;
import java.util.concurrent.Executor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class EngineConfig {

    @Bean
    public RehearsalEngine rehearsalEngine(RehearsalProperties p) {
        return new RehearsalEngine(new EngineSettings(p.sandboxUrl(), p.sandboxUsername(), p.sandboxPassword(),
                p.sourceSchema(), p.iterations(), p.loadThreads(), p.statementTimeoutSeconds(),
                p.maxBlockMs(), p.regressionFactor(), p.minRegressionMs()));
    }

    /** One worker only: running two rehearsals at once would distort the timings. */
    @Bean(name = "rehearsalExecutor")
    public Executor rehearsalExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(10);
        executor.setThreadNamePrefix("rehearsal-");
        executor.initialize();
        return executor;
    }
}
