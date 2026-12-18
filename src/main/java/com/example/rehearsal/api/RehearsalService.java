package com.example.rehearsal.api;

import com.example.rehearsal.domain.Finding;
import com.example.rehearsal.domain.FindingRepository;
import com.example.rehearsal.domain.MetricRepository;
import com.example.rehearsal.domain.QueryMetric;
import com.example.rehearsal.domain.RehearsalRun;
import com.example.rehearsal.domain.RunRepository;
import com.example.rehearsal.domain.RunStatus;
import com.example.rehearsal.engine.RehearsalEngine;
import com.example.rehearsal.engine.RehearsalReport;
import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Phase;
import com.example.rehearsal.model.QueryResult;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
public class RehearsalService {
    private static final Logger log = LoggerFactory.getLogger(RehearsalService.class);

    private final RehearsalEngine engine;
    private final RunRepository runs;
    private final FindingRepository findings;
    private final MetricRepository metrics;
    private final Executor executor;

    public RehearsalService(RehearsalEngine engine, RunRepository runs, FindingRepository findings,
                            MetricRepository metrics, @Qualifier("rehearsalExecutor") Executor executor) {
        this.engine = engine;
        this.runs = runs;
        this.findings = findings;
        this.metrics = metrics;
        this.executor = executor;
    }

    /** Validates the input, stores a QUEUED run and starts the rehearsal in the background. */
    public long submit(String migrationSql, String workloadSql) {
        engine.validate(migrationSql, workloadSql);
        RehearsalRun run = new RehearsalRun();
        run.setStatus(RunStatus.QUEUED);
        run.setStartedAt(LocalDateTime.now());
        run.setMigrationScript(migrationSql);
        long id = runs.save(run).getId();
        try {
            executor.execute(() -> process(id, migrationSql, workloadSql));
        } catch (RejectedExecutionException e) {
            fail(id, "Too many rehearsals are waiting");
            throw e;
        }
        return id;
    }

    void process(long id, String migrationSql, String workloadSql) {
        RehearsalRun run = runs.findById(id).orElseThrow();
        run.setStatus(RunStatus.RUNNING);
        runs.save(run);
        try {
            RehearsalReport report = engine.rehearse(migrationSql, workloadSql);
            for (FindingData f : report.findings()) {
                Finding row = new Finding();
                row.setRunId(id);
                row.setRuleName(f.ruleName());
                row.setSeverity(f.severity());
                row.setMessage(f.message());
                row.setSuggestion(f.suggestion());
                findings.save(row);
            }
            for (QueryResult q : report.metrics()) {
                QueryMetric row = new QueryMetric();
                row.setRunId(id);
                row.setQueryNo(q.queryNo());
                row.setQueryText(q.sql());
                row.setPhase(q.phase());
                row.setP50Ms(q.p50Ms());
                row.setP95Ms(q.p95Ms());
                row.setExplainPlan(q.explainPlan());
                row.setError(q.error());
                metrics.save(row);
            }
            run.setVerdict(report.verdict());
            run.setMigrationMs(report.migrationMs());
            run.setMaxBlockedMs(report.maxBlockedMs());
            run.setStatus(RunStatus.COMPLETED);
        } catch (Exception e) {
            log.error("Rehearsal {} failed", id, e);
            run.setStatus(RunStatus.FAILED);
            run.setErrorMessage(String.valueOf(e.getMessage()));
        }
        run.setDurationMs(Duration.between(run.getStartedAt(), LocalDateTime.now()).toMillis());
        runs.save(run);
    }

    private void fail(long id, String message) {
        runs.findById(id).ifPresent(r -> {
            r.setStatus(RunStatus.FAILED);
            r.setErrorMessage(message);
            runs.save(r);
        });
    }

    public List<RunSummary> list() {
        return runs.findTop50ByOrderByIdDesc().stream().map(this::summary).toList();
    }

    public RunDetail get(long id) {
        RehearsalRun r = runs.findById(id).orElseThrow(() -> new NoSuchElementException("Run " + id + " not found"));
        List<FindingView> fv = findings.findByRunIdOrderByIdAsc(id).stream()
                .map(f -> new FindingView(f.getRuleName(), f.getSeverity(), f.getMessage(), f.getSuggestion()))
                .toList();
        return new RunDetail(id, r.getStatus(), r.getVerdict(), r.getStartedAt(), r.getDurationMs(),
                r.getMigrationMs(), r.getMaxBlockedMs(), r.getErrorMessage(), r.getMigrationScript(),
                fv, compare(metrics.findByRunIdOrderByQueryNoAscPhaseAsc(id)));
    }

    private List<QueryComparison> compare(List<QueryMetric> rows) {
        List<QueryComparison> out = new ArrayList<>();
        for (QueryMetric before : rows) {
            if (before.getPhase() != Phase.BEFORE) {
                continue;
            }
            rows.stream().filter(a -> a.getPhase() == Phase.AFTER && a.getQueryNo() == before.getQueryNo())
                    .findFirst().ifPresent(after -> out.add(new QueryComparison(before.getQueryNo(),
                            before.getQueryText(), before.getP50Ms(), before.getP95Ms(), before.getExplainPlan(),
                            before.getError(), after.getP50Ms(), after.getP95Ms(), after.getExplainPlan(),
                            after.getError())));
        }
        return out;
    }

    private RunSummary summary(RehearsalRun r) {
        return new RunSummary(r.getId(), r.getStatus(), r.getVerdict(), r.getStartedAt(), r.getDurationMs());
    }
}
