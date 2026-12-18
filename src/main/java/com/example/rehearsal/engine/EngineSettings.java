package com.example.rehearsal.engine;

public record EngineSettings(
        String jdbcUrl, String username, String password, String sourceSchema,
        int iterations, int loadThreads, int statementTimeoutSeconds,
        long maxBlockMs, double regressionFactor, double minRegressionMs) { }
