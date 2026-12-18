package com.example.rehearsal.engine;

import com.example.rehearsal.analyzer.SqlSplitter;
import com.example.rehearsal.analyzer.SqlStatement;
import com.example.rehearsal.analyzer.StaticAnalyzer;
import com.example.rehearsal.executor.ExecutionResult;
import com.example.rehearsal.executor.MigrationExecutor;
import com.example.rehearsal.load.LoadResult;
import com.example.rehearsal.load.LoadSimulator;
import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Phase;
import com.example.rehearsal.model.QueryResult;
import com.example.rehearsal.model.Severity;
import com.example.rehearsal.model.Verdict;
import com.example.rehearsal.report.VerdictEngine;
import com.example.rehearsal.sandbox.SandboxManager;
import com.example.rehearsal.workload.WorkloadRunner;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Runs the whole rehearsal. Plain Java and JDBC, no Spring. */
public class RehearsalEngine {
    private final EngineSettings settings;
    private final SandboxManager sandbox;
    private final StaticAnalyzer analyzer;
    private final VerdictEngine verdicts;

    public RehearsalEngine(EngineSettings settings) {
        this.settings = settings;
        this.sandbox = new SandboxManager(settings);
        this.analyzer = StaticAnalyzer.withDefaultRules(settings.sourceSchema());
        this.verdicts = new VerdictEngine(settings);
    }

    /** Deletes sandbox schemas left over from an interrupted run. */
    public void cleanLeftovers() throws SQLException {
        sandbox.dropLeftovers();
    }

    /** Throws IllegalArgumentException if the input cannot be accepted. */
    public void validate(String migrationSql, String workloadSql) {
        if (SqlSplitter.split(migrationSql).isEmpty()) {
            throw new IllegalArgumentException("The migration file contains no SQL statements");
        }
        parseWorkload(workloadSql);
    }

    private List<SqlStatement> parseWorkload(String workloadSql) {
        List<SqlStatement> queries = SqlSplitter.split(workloadSql == null ? "" : workloadSql);
        String source = settings.sourceSchema().toUpperCase(Locale.ROOT) + ".";
        for (SqlStatement q : queries) {
            String sql = q.normalized();
            if (!(sql.startsWith("SELECT ") || sql.startsWith("WITH "))
                    || sql.matches(".*\\b(INSERT|UPDATE|DELETE|INTO)\\b.*") || sql.contains(source)) {
                throw new IllegalArgumentException(
                        "Workload may contain only read-only SELECT queries without schema names: " + q.text());
            }
        }
        return queries;
    }

    public RehearsalReport rehearse(String migrationSql, String workloadSql) throws SQLException {
        validate(migrationSql, workloadSql);
        List<SqlStatement> migration = SqlSplitter.split(migrationSql);
        List<SqlStatement> workload = parseWorkload(workloadSql);
        List<FindingData> findings = new ArrayList<>(analyzer.analyze(migration));

        if (findings.stream().anyMatch(f -> f.severity() == Severity.BLOCKER)) {
            return new RehearsalReport(Verdict.BLOCK, findings, List.of(), 0, 0); // never executed
        }
        if (workload.isEmpty()) {
            findings.add(new FindingData("NoWorkload", Severity.LOW,
                    "No workload file, so broken or slower queries cannot be detected.",
                    "Upload your most frequent SELECT queries."));
        }

        String schema = SandboxManager.newSchemaName();
        try {
            sandbox.create(schema);
            WorkloadRunner runner = new WorkloadRunner(settings.iterations(), settings.statementTimeoutSeconds());
            List<QueryResult> before = measure(runner, schema, workload, Phase.BEFORE);

            ExecutionResult execution;
            LoadResult load;
            try (LoadSimulator simulator = new LoadSimulator(sandbox, settings, schema);
                 Connection c = sandbox.connect(schema)) {
                simulator.start();
                pause(1000); // let the traffic warm up
                simulator.startMeasuring();
                execution = new MigrationExecutor(settings.statementTimeoutSeconds()).execute(c, migration);
                load = simulator.stop();
            }

            List<QueryResult> after = measure(runner, schema, workload, Phase.AFTER);
            findings.addAll(verdicts.evaluate(execution, load, before, after));
            List<QueryResult> metrics = new ArrayList<>(before);
            metrics.addAll(after);
            return new RehearsalReport(verdicts.verdict(findings), findings, metrics,
                    execution.durationMs(), load.maxLatencyMs());
        } finally {
            sandbox.drop(schema);
        }
    }

    private List<QueryResult> measure(WorkloadRunner runner, String schema, List<SqlStatement> queries,
                                      Phase phase) throws SQLException {
        try (Connection c = sandbox.connect(schema)) {
            return runner.run(c, queries, phase);
        }
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Rehearsal interrupted", e);
        }
    }
}
