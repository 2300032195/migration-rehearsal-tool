package com.example.rehearsal.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.rehearsal.engine.EngineSettings;
import com.example.rehearsal.executor.ExecutionResult;
import com.example.rehearsal.load.LoadResult;
import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Phase;
import com.example.rehearsal.model.QueryResult;
import com.example.rehearsal.model.Severity;
import com.example.rehearsal.model.Verdict;
import java.util.List;
import org.junit.jupiter.api.Test;

class VerdictEngineTest {
    private final VerdictEngine engine = new VerdictEngine(
            new EngineSettings("", "", "", "shop_source", 20, 8, 600, 1000, 1.5, 10));
    private final ExecutionResult ok = new ExecutionResult(20, null);
    private final LoadResult quiet = new LoadResult(1000, 15, 0, null);

    private QueryResult q(Phase phase, double p95, String plan, String error) {
        return new QueryResult(1, "SELECT 1", phase, p95 / 2, p95, plan, error);
    }

    private List<FindingData> evaluate(ExecutionResult e, LoadResult l, QueryResult before, QueryResult after) {
        return engine.evaluate(e, l, List.of(before), List.of(after));
    }

    @Test
    void noProblemsIsSafe() {
        List<FindingData> f = evaluate(ok, quiet, q(Phase.BEFORE, 2, "type=ref ", null),
                q(Phase.AFTER, 2.5, "type=ref ", null));
        assertTrue(f.isEmpty());
        assertEquals(Verdict.SAFE, engine.verdict(f));
    }

    @Test
    void queryThatBreaksIsBlock() {
        List<FindingData> f = evaluate(ok, quiet, q(Phase.BEFORE, 2, "x", null), q(Phase.AFTER, 0, null, "Unknown column"));
        assertEquals(Verdict.BLOCK, engine.verdict(f));
    }

    @Test
    void failedMigrationIsBlock() {
        List<FindingData> f = evaluate(new ExecutionResult(5, "Statement 1 failed"), quiet,
                q(Phase.BEFORE, 2, "x", null), q(Phase.AFTER, 2, "x", null));
        assertEquals(Verdict.BLOCK, engine.verdict(f));
    }

    @Test
    void longBlockingIsRisky() {
        List<FindingData> f = evaluate(ok, new LoadResult(500, 4400, 0, null),
                q(Phase.BEFORE, 2, "x", null), q(Phase.AFTER, 2, "x", null));
        assertEquals(Verdict.RISKY, engine.verdict(f));
    }

    @Test
    void bigRegressionIsRisky() {
        List<FindingData> f = evaluate(ok, quiet, q(Phase.BEFORE, 10, "x", null), q(Phase.AFTER, 60, "x", null));
        assertEquals(Verdict.RISKY, engine.verdict(f));
    }

    @Test
    void tinyRegressionIsIgnored() {
        List<FindingData> f = evaluate(ok, quiet, q(Phase.BEFORE, 0.2, "x", null), q(Phase.AFTER, 0.9, "x", null));
        assertEquals(Verdict.SAFE, engine.verdict(f));
    }

    @Test
    void newFullScanIsRisky() {
        List<FindingData> f = evaluate(ok, quiet, q(Phase.BEFORE, 2, "type=ref ", null),
                q(Phase.AFTER, 2, "type=ALL key=null", null));
        assertEquals(Verdict.RISKY, engine.verdict(f));
    }

    @Test
    void loadErrorsAreRisky() {
        List<FindingData> f = evaluate(ok, new LoadResult(100, 10, 3, "Table doesn't exist"),
                q(Phase.BEFORE, 2, "x", null), q(Phase.AFTER, 2, "x", null));
        assertEquals(Verdict.RISKY, engine.verdict(f));
    }

    @Test
    void highStaticFindingIsRiskyAndLowIsSafe() {
        assertEquals(Verdict.RISKY, engine.verdict(List.of(new FindingData("r", Severity.HIGH, "m", "s"))));
        assertEquals(Verdict.SAFE, engine.verdict(List.of(new FindingData("r", Severity.LOW, "m", "s"))));
    }

    @Test
    void blockerBeatsEverything() {
        assertEquals(Verdict.BLOCK, engine.verdict(List.of(
                new FindingData("a", Severity.HIGH, "m", "s"), new FindingData("b", Severity.BLOCKER, "m", "s"))));
    }
}
