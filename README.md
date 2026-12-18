# Migration Rehearsal Tool

Upload a MySQL migration script. The tool runs it on a **temporary copy** of your database, measures what
happens, and answers with one verdict:

| Verdict | Meaning |
|---|---|
| **SAFE** | Nothing dangerous was found or measured. |
| **RISKY** | It may be slow, may block other queries, or is a destructive operation. |
| **BLOCK** | It fails, or it breaks a query your application uses. |

Every verdict comes with the findings, before/after timings and safer alternatives.

> Results are **risk indicators, not guarantees**. A sandbox on your laptop is not your production server.

---

## 1. What was tested while building this project

Be aware of what has and has not been run, so you know what to expect on your first start.

| Part | Status |
|---|---|
| Seed SQL (200,000 customers, 1,000,000 orders) | Run on MySQL 8.0.46: loads in about 10 s |
| Engine (SQL splitter, rules, sandbox, workload, load, executor, verdicts) | Compiled with Java 17 and run end to end on MySQL 8.0.46 with all 3 demos |
| Unit tests for splitter, rules, verdict engine and validation (34 tests) | Pass |
| Security: restricted MySQL account, hostile scripts, cleanup of leftovers | Checked on real MySQL |
| Demo shell script | Run against a mock server |
| **Spring Boot layer** (REST API, JPA, Thymeleaf pages, security), `RehearsalServiceTest` (Mockito), Dockerfile, Docker Compose, PowerShell script | **Written and reviewed carefully, but not executed**, because the build environment could not download Maven dependencies |

So the first `mvn test` or `docker compose up --build` on your machine is the first real run of the Spring layer.
If something fails, see `docs/TROUBLESHOOTING.md` and send me the error message.

The engine tests used the MariaDB JDBC driver (the only one available offline). The application itself uses the
official MySQL driver (`mysql-connector-j`).

### Spring Boot version

The project pins **Spring Boot 3.5.16**, as your brief requires Boot 3.x. 3.5.16 is the **last free 3.x release**
(open-source support ended 30 June 2026), so it is fine for learning and demos. For a real long-lived deployment,
plan an upgrade to Spring Boot 4.1. Because 3.x is no longer current, **do not generate the project from
Spring Initializr**. Import this project instead (section 4).

MySQL 8.0 is used as requested. Oracle's lifecycle for 8.0 ends in 2026, so for production consider 8.4 LTS
(change `mysql:8.0` to `mysql:8.4` in `docker-compose.yml`; I have only tested 8.0).

---

## 2. How it works

1. **Upload** a migration `.sql` and optionally a `workload.sql` (read-only `SELECT` queries your app runs often).
2. **Static analysis**: rules look for risky SQL (drop column, change type, `UPDATE`/`DELETE` without `WHERE`, ...).
3. **Sandbox**: a schema `rehearsal_<random>` is created and filled with a copy of `shop_source`.
4. **Baseline**: every workload query runs 20 times, giving p50 and p95 latency and an `EXPLAIN` plan.
5. **Load**: 8 threads send reads and row-locking no-op updates while the migration runs.
6. **Migration** runs in the sandbox. Time, errors and the longest wait of the background traffic are recorded.
7. **Comparison**: the workload runs again to find broken queries and regressions.
8. **Verdict + suggestions** are stored in the metadata database.
9. **Cleanup**: the sandbox schema is dropped.

Details: `docs/ARCHITECTURE.md`.

---

## 3. Prerequisites

| Tool | Notes |
|---|---|
| JDK 17 | `java -version` should say 17 |
| Docker Desktop | Runs MySQL (and optionally the app) |
| Eclipse IDE for Enterprise Java and Web Developers | To edit and run the code |
| Postman, DBeaver | Optional but useful |
| Git | Optional |

Maven does not need to be installed: Eclipse has it built in, and Docker builds the app itself.

---

## 4. Quick start A: everything in Docker (easiest)

```bash
cd migration-rehearsal-tool
cp .env.example .env          # Windows PowerShell: Copy-Item .env.example .env
# edit .env and change the passwords (letters and digits only)
docker compose up -d --build
docker compose logs -f mysql   # wait until the seed finishes (about 1 to 2 minutes the first time)
```

When `docker compose ps` shows `mysql` as **healthy**, the app starts. Open <http://localhost:8080>
and log in with `API_USERNAME` / `API_PASSWORD` from your `.env`.

Run the demo (new terminal):

```bash
API_PASSWORD=your_password ./demo/run-demo.sh                 # macOS / Linux / Git Bash
$env:API_PASSWORD="your_password"; .\demo\run-demo.ps1        # Windows PowerShell
```

Stop: `docker compose down`. Delete all data too: `docker compose down -v`.

---

## 5. Quick start B: run the app from Eclipse (best for learning)

### 5.1 Start only the database
```bash
cp .env.example .env
docker compose up -d mysql
docker compose ps      # wait for "healthy" (first start about 1 to 2 minutes)
```
MySQL is now on `localhost:3307`. The defaults in `application.properties` match `.env.example`. If you
changed passwords in `.env`, set the same values as environment variables in the Eclipse run configuration
(step 5.3).

### 5.2 Import the project
1. Eclipse: **File → Import → Maven → Existing Maven Projects → Next**.
2. Browse to the `migration-rehearsal-tool` folder (the one containing `pom.xml`) → **Finish**.
3. Wait for the bottom-right progress bar (Maven downloads dependencies).
4. Right-click the project → **Maven → Update Project…** → OK.
5. Project properties → **Java Build Path → Libraries**: JRE must be Java 17. If not, **Edit → Alternate JRE**.

### 5.3 Run
1. Open `src/main/java/com/example/rehearsal/MigrationRehearsalApplication.java`.
2. Right-click → **Run As → Java Application**.
3. The console should end with `Started MigrationRehearsalApplication`.
4. Open <http://localhost:8080> (user `admin`, password `change_me_api`, unless you changed it).

Custom passwords: **Run → Run Configurations → Java Application → (your app) → Environment tab → Add**:
`META_DB_PASSWORD`, `SANDBOX_DB_PASSWORD`, `API_PASSWORD`.

### 5.4 Package layout (matches the brief)
`api`, `analyzer`, `sandbox`, `workload`, `load`, `executor`, `report`, `domain` plus `model`, `engine`,
`config`. The packages `model` and `engine` contain the plain-Java engine; `config` wires Spring.

---

## 6. Using the tool

**curl**
```bash
curl -u admin:change_me_api -H "X-Rehearsal-Client: curl" \
     -F migration=@demo/2-risky.sql -F workload=@demo/workload.sql \
     http://localhost:8080/api/rehearsals
# -> {"id":1,"status":"QUEUED","statusUrl":"/api/rehearsals/1"}

curl -u admin:change_me_api http://localhost:8080/api/rehearsals/1     # JSON result
```
Open <http://localhost:8080/reports/1> for the readable report (it refreshes itself while running).

**Postman**: *Import* `postman_collection.json`. In "Submit rehearsal", open **Body** and choose the files
`migration` (required) and `workload` (optional). The header `X-Rehearsal-Client` is required on uploads
(it protects against cross-site form submissions; any value works).

**API**

| Method | URL | Purpose |
|---|---|---|
| POST | `/api/rehearsals` | Upload `migration` and optional `workload` (multipart). Returns 202 and an id |
| GET | `/api/rehearsals` | Last 50 runs |
| GET | `/api/rehearsals/{id}` | Full result: verdict, findings, before/after timings |
| GET | `/` , `/reports/{id}` | HTML pages |

Errors: 400 invalid input, 401 not logged in, 404 unknown run, 413 file over 1 MB, 429 queue full.
A run's status is `QUEUED → RUNNING → COMPLETED` (or `FAILED` if the tool itself had a problem, e.g. database down).
Rehearsals run **one at a time** so timings stay fair.

**Workload file rules**: only `SELECT` statements, separated by `;`, no schema prefix (write `orders`, not `shop_source.orders`).

---

## 7. The three demos

Run with the Docker setup or Eclipse. Measured on MySQL 8.0.46 in the build environment (your numbers will differ):

| File | What it does | Verdict | Why |
|---|---|---|---|
| `demo/1-safe.sql` | `ADD COLUMN nickname VARCHAR(50) NULL` | **SAFE** | Instant change; migration took 21 ms |
| `demo/2-risky.sql` | `MODIFY COLUMN total DECIMAL(14,2) NOT NULL` on 1,000,000 rows | **RISKY** | Rebuilds the table; migration 4.4 s and background traffic waited 4.4 s |
| `demo/3-breaking.sql` | `DROP COLUMN phone` | **BLOCK** | Workload query 3 reads `phone` and fails after the migration |

A fast machine may rebuild the table in under 1 second. The result is still RISKY, because the type change is also flagged by the static rule. The verdict becomes BLOCK only if the migration fails or breaks a workload query.

---

## 8. Tests

Eclipse: right-click the project → **Run As → Maven test** (or **JUnit Test**). Command line with Maven installed:
`mvn test`.

| Test class | Covers |
|---|---|
| `SqlSplitterTest` | quotes, comments, `/*! */`, `DELIMITER` rejection |
| `StaticAnalyzerTest` | every risk rule and false-positive cases |
| `VerdictEngineTest` | SAFE / RISKY / BLOCK decisions and thresholds |
| `RehearsalEngineValidationTest` | upload validation (no database needed) |
| `RehearsalServiceTest` | Mockito: run lifecycle, failure handling |

These tests need no database. Database behaviour is covered by running the demos.

---

## 9. Configuration (`application.properties`)

| Property | Default | Meaning |
|---|---|---|
| `rehearsal.iterations` | 20 | Measured runs per query |
| `rehearsal.load-threads` | 8 | Background threads |
| `rehearsal.max-block-ms` | 1000 | Wait above this counts as blocking |
| `rehearsal.regression-factor` / `min-regression-ms` | 1.5 / 10 | p95 must grow by both to be a regression |
| `rehearsal.statement-timeout-seconds` | 600 | Per-statement limit |
| `rehearsal.source-schema` | shop_source | Database that is copied |

To rehearse **your own** database: point `rehearsal.source-schema` at it, and in `docker/mysql/01-users.sh` grant
`SELECT` on that schema to `sandbox_user`. For a database that is not in this Docker container, create the
`sandbox_user` yourself with the same two grants and set `DB_HOST` / `DB_PORT`.

---

## 10. Security

The tool runs uploaded SQL, so it has several layers:

1. **Restricted MySQL account (the real protection).** `sandbox_user` has full rights only on schemas named
   `rehearsal_%` and **read-only** access to `shop_source`. It cannot touch the metadata schema (`tool_meta`, deliberately named
   so it does not match `rehearsal_%`), create users or change server settings. Checked on a real server.
2. **Static blocklist.** `USE`, `GRANT`, `DROP DATABASE`, `SET GLOBAL`, `INTO OUTFILE`, stored programs and any
   `shop_source.` reference give BLOCK and are never executed.
3. **Login.** HTTP Basic authentication on every URL. Change `API_PASSWORD`.
4. **Network.** MySQL and the app are published on `127.0.0.1` only. Never publish port 3307.
5. **Limits.** 1 MB uploads, statement timeout, one rehearsal at a time.

HTTP Basic sends the password in clear text unless you use HTTPS (section 11).

---

## 11. Deployment

**Local demo** (no deployment needed): section 4.

**One Linux server (VPS) with Docker:**
1. Install Docker, copy the project, create `.env` with strong passwords.
2. `docker compose up -d --build`. Ports stay bound to `127.0.0.1`.
3. Put a reverse proxy with HTTPS in front. Example Caddyfile (Caddy gets the certificate automatically):
   ```
   rehearsal.example.com {
       reverse_proxy 127.0.0.1:8080
   }
   ```
4. Firewall: allow only 80/443 (and SSH). Restrict who can reach the site (VPN or IP allow-list) if possible.
5. Restart and logs: `docker compose restart app`, `docker compose logs -f app`.

Back up the `mysql_data` volume if you want to keep rehearsal history.

---

## 12. Limitations

- Sandbox hardware, data distribution and traffic differ from production. Treat results as indicators.
- Copied: tables, indexes, foreign keys, data. **Not copied**: views, triggers, stored routines, events, users.
- The built-in sample data is a demo shop. Copying a very large database takes time and disk space.
- Load traffic is generic (primary-key reads and no-op updates on tables with one integer primary key).
- Migrations that use `DELIMITER`, triggers or stored procedures are rejected.
- Only MySQL-compatible SQL. Tested with MySQL 8.0 / InnoDB.

---

## 13. Project structure

```
migration-rehearsal-tool/
├── pom.xml, Dockerfile, docker-compose.yml, .env.example
├── docker/mysql/        01-users.sh  02-schema.sql  03-seed.sql   (run automatically on first start)
├── demo/                1-safe.sql 2-risky.sql 3-breaking.sql workload.sql run-demo.sh run-demo.ps1
├── docs/                ARCHITECTURE.md  TROUBLESHOOTING.md
├── postman_collection.json
└── src/
    ├── main/java/com/example/rehearsal/
    │   ├── analyzer/    SqlSplitter, RiskRule (Strategy interface), one class per rule, StaticAnalyzer
    │   ├── sandbox/     SandboxManager (create, copy, drop)
    │   ├── workload/    WorkloadRunner (p50, p95, EXPLAIN)
    │   ├── load/        LoadSimulator (threads, ExecutorService)
    │   ├── executor/    MigrationExecutor
    │   ├── report/      VerdictEngine, SuggestionService
    │   ├── engine/      RehearsalEngine (runs the 9 steps), settings, report
    │   ├── model/       enums and plain records
    │   ├── domain/      JPA entities and repositories
    │   ├── api/         controllers, service, exception handler
    │   └── config/      properties, security, beans
    ├── main/resources/  application.properties, templates/, static/css/
    └── test/java/       JUnit and Mockito tests
```

### Adding a new risk rule (Strategy pattern)
1. Create `MyRule implements RiskRule` (or extend `PatternRule` with a regex) in `analyzer`.
2. Add `new MyRule()` to the list in `StaticAnalyzer.withDefaultRules`.
3. Add a test in `StaticAnalyzerTest`.

The analyzer's own logic never changes.
