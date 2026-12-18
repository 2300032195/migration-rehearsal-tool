CREATE DATABASE IF NOT EXISTS tool_meta CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS shop_source CHARACTER SET utf8mb4;

USE tool_meta;

CREATE TABLE IF NOT EXISTS rehearsal_run (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    status           VARCHAR(20)  NOT NULL,
    verdict          VARCHAR(10),
    started_at       DATETIME(6)  NOT NULL,
    duration_ms      BIGINT,
    migration_ms     BIGINT,
    max_blocked_ms   BIGINT,
    migration_script MEDIUMTEXT   NOT NULL,
    error_message    TEXT
);

CREATE TABLE IF NOT EXISTS finding (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id     BIGINT      NOT NULL,
    rule_name  VARCHAR(60) NOT NULL,
    severity   VARCHAR(10) NOT NULL,
    message    TEXT        NOT NULL,
    suggestion TEXT        NOT NULL,
    FOREIGN KEY (run_id) REFERENCES rehearsal_run(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS query_metric (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    run_id       BIGINT      NOT NULL,
    query_no     INT         NOT NULL,
    query_text   MEDIUMTEXT  NOT NULL,
    phase        VARCHAR(10) NOT NULL,
    p50_ms       DOUBLE      NOT NULL,
    p95_ms       DOUBLE      NOT NULL,
    explain_plan TEXT,
    error        TEXT,
    FOREIGN KEY (run_id) REFERENCES rehearsal_run(id) ON DELETE CASCADE
);
