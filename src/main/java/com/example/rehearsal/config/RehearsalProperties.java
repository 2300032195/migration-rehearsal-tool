package com.example.rehearsal.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Values come from application.properties (prefix "rehearsal"). */
@ConfigurationProperties(prefix = "rehearsal")
public record RehearsalProperties(
        String sandboxUrl, String sandboxUsername, String sandboxPassword, String sourceSchema,
        int iterations, int loadThreads, int statementTimeoutSeconds,
        long maxBlockMs, double regressionFactor, double minRegressionMs,
        String apiUsername, String apiPassword) { }
