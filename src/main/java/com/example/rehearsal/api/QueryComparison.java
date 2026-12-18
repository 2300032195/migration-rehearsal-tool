package com.example.rehearsal.api;

/** One workload query with its BEFORE and AFTER measurements side by side. */
public record QueryComparison(int queryNo, String sql,
                              double beforeP50Ms, double beforeP95Ms, String beforePlan, String beforeError,
                              double afterP50Ms, double afterP95Ms, String afterPlan, String afterError) { }
