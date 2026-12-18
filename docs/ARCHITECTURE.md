# Architecture

## Components

| Component | Class | Job |
|---|---|---|
| Static Analyzer | `StaticAnalyzer` + `RiskRule` classes | Finds risky SQL without running it |
| Sandbox Manager | `SandboxManager` | Creates `rehearsal_<id>`, copies tables and rows, drops it |
| Workload Runner | `WorkloadRunner` | 1 warm-up + 20 timed runs per query, p50/p95, `EXPLAIN` |
| Load Simulator | `LoadSimulator` | Background threads (`ExecutorService`) |
| Migration Executor | `MigrationExecutor` | Runs statements in order, stops at first error |
| Report Generator | `VerdictEngine`, `SuggestionService` | Findings from measurements, verdict, advice |
| Orchestrator | `RehearsalEngine` | Runs the nine steps |
| Application layer | `RehearsalService`, controllers | Async jobs, persistence, REST and HTML |

The engine (`model`, `analyzer`, `sandbox`, `workload`, `load`, `executor`, `report`, `engine`) uses only JDBC
and the JDK, so it is easy to test. Spring Boot only adds the web layer, JPA history and configuration.

## Two databases, three accounts

```
 shop_source  (sample data, read-only for the tool)
 rehearsal_*  (temporary copies; sandbox_user has ALL privileges here only)
 tool_meta    (history: rehearsal_run, finding, query_metric; meta_user only)
```
`root` is used only by the MySQL image to run the init scripts.

## Request flow

```
POST /api/rehearsals ──> validate ──> save run (QUEUED) ──> 202 + id
                                          │
                       single worker thread: RehearsalService.process
                                          │ status RUNNING
                                  RehearsalEngine.rehearse
   split → static rules ─(BLOCKER?)─> BLOCK, nothing executed
        → create + fill sandbox → baseline → start load → migrate → stop load
        → after-measurements → verdict → DROP sandbox (always, in finally)
                                          │
                       save findings + metrics, status COMPLETED (or FAILED)
```

## Verdict rules (`VerdictEngine`)

| Condition | Severity | Result |
|---|---|---|
| Statement that could escape the sandbox | BLOCKER | BLOCK (not executed) |
| Migration statement fails | BLOCKER | BLOCK |
| Query worked before but fails after | BLOCKER | BLOCK |
| Static HIGH rule (drop column/table, modify, rename, `UPDATE`/`DELETE` without `WHERE`) | HIGH | RISKY |
| Background operation waited more than `max-block-ms` | HIGH | RISKY |
| Background operations failed during migration | HIGH | RISKY |
| p95 grew by 1.5x **and** at least 10 ms | HIGH | RISKY |
| Query now does a full table scan | MEDIUM | RISKY |
| Query already failed before migration; NOT NULL column without default | MEDIUM | RISKY |
| New index / no workload supplied | LOW | does not change SAFE |

The thresholds are in `application.properties`.

## Why measurement is trustworthy enough

- Load operations are only counted if they finish after the migration started, and the load is stopped (threads joined)
  before the AFTER measurements.
- The load only issues no-op updates (`SET id = id`), so data never changes between BEFORE and AFTER.
- Rehearsals run one at a time.

## Tables (metadata)

`rehearsal_run(id, status, verdict, started_at, duration_ms, migration_ms, max_blocked_ms, migration_script, error_message)`  
`finding(id, run_id, rule_name, severity, message, suggestion)`  
`query_metric(id, run_id, query_no, query_text, phase, p50_ms, p95_ms, explain_plan, error)`

Tables are created by `docker/mysql/02-schema.sql` (Hibernate is set to `ddl-auto=none`).
