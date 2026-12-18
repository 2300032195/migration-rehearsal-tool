package com.example.rehearsal.report;

import com.example.rehearsal.engine.EngineSettings;
import com.example.rehearsal.executor.ExecutionResult;
import com.example.rehearsal.load.LoadResult;
import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.QueryResult;
import com.example.rehearsal.model.Severity;
import com.example.rehearsal.model.Verdict;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VerdictEngine {
    private final EngineSettings settings;
    private final SuggestionService suggestions = new SuggestionService();

    public VerdictEngine(EngineSettings settings) {
        this.settings = settings;
    }

    /** Turns measurements into findings. */
    public List<FindingData> evaluate(ExecutionResult execution, LoadResult load,
                                      List<QueryResult> before, List<QueryResult> after) {
        List<FindingData> out = new ArrayList<>();
        if (execution.error() != null) {
            out.add(new FindingData("MigrationFailed", Severity.BLOCKER, execution.error(),
                    suggestions.forFailedMigration()));
        }
        if (load.maxLatencyMs() > settings.maxBlockMs()) {
            out.add(new FindingData("Blocking", Severity.HIGH,
                    "A background operation waited " + load.maxLatencyMs() + " ms during the migration.",
                    suggestions.forBlocking()));
        }
        if (load.errors() > 0) {
            out.add(new FindingData("LoadErrors", Severity.HIGH,
                    load.errors() + " background operations failed. First error: " + load.firstError(),
                    suggestions.forBlocking()));
        }
        for (int i = 0; i < before.size(); i++) {
            compare(before.get(i), after.get(i), out);
        }
        return out;
    }

    private void compare(QueryResult before, QueryResult after, List<FindingData> out) {
        String name = "Query " + before.queryNo();
        if (before.error() != null) {
            out.add(new FindingData("InvalidWorkloadQuery", Severity.MEDIUM,
                    name + " already failed before the migration: " + before.error(),
                    "Correct the workload file so the query can be compared."));
        } else if (after.error() != null) {
            out.add(new FindingData("BrokenQuery", Severity.BLOCKER,
                    name + " works before but fails after the migration: " + after.error(),
                    suggestions.forBrokenQuery()));
        } else {
            if (after.p95Ms() > before.p95Ms() * settings.regressionFactor()
                    && after.p95Ms() - before.p95Ms() >= settings.minRegressionMs()) {
                out.add(new FindingData("PerformanceRegression", Severity.HIGH,
                        String.format(Locale.ROOT, "%s p95 rose from %.2f ms to %.2f ms.",
                                name, before.p95Ms(), after.p95Ms()),
                        suggestions.forRegression()));
            }
            if (isFullScan(after) && !isFullScan(before)) {
                out.add(new FindingData("FullTableScan", Severity.MEDIUM,
                        name + " now performs a full table scan.", suggestions.forRegression()));
            }
        }
    }

    private boolean isFullScan(QueryResult r) {
        return r.explainPlan() != null && r.explainPlan().contains("type=ALL ");
    }

    public Verdict verdict(List<FindingData> findings) {
        if (findings.stream().anyMatch(f -> f.severity() == Severity.BLOCKER)) {
            return Verdict.BLOCK;
        }
        boolean risky = findings.stream()
                .anyMatch(f -> f.severity() == Severity.HIGH || f.severity() == Severity.MEDIUM);
        return risky ? Verdict.RISKY : Verdict.SAFE;
    }
}
