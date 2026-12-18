package com.example.rehearsal.domain;

import com.example.rehearsal.model.Verdict;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "rehearsal_run")
public class RehearsalRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RunStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict")
    private Verdict verdict;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "migration_ms")
    private Long migrationMs;

    @Column(name = "max_blocked_ms")
    private Long maxBlockedMs;

    @Column(name = "migration_script", nullable = false)
    private String migrationScript;

    @Column(name = "error_message")
    private String errorMessage;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public RunStatus getStatus() { return status; }
    public void setStatus(RunStatus status) { this.status = status; }
    public Verdict getVerdict() { return verdict; }
    public void setVerdict(Verdict verdict) { this.verdict = verdict; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public Long getDurationMs() { return durationMs; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }
    public Long getMigrationMs() { return migrationMs; }
    public void setMigrationMs(Long migrationMs) { this.migrationMs = migrationMs; }
    public Long getMaxBlockedMs() { return maxBlockedMs; }
    public void setMaxBlockedMs(Long maxBlockedMs) { this.maxBlockedMs = maxBlockedMs; }
    public String getMigrationScript() { return migrationScript; }
    public void setMigrationScript(String migrationScript) { this.migrationScript = migrationScript; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
