package com.example.rehearsal.model;

/** Measurement of one workload query. error is null when the query ran successfully. */
public record QueryResult(int queryNo, String sql, Phase phase, double p50Ms, double p95Ms,
                          String explainPlan, String error) { }
