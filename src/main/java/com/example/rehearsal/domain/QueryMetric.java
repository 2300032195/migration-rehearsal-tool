package com.example.rehearsal.domain;

import com.example.rehearsal.model.Phase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "query_metric")
public class QueryMetric {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false)
    private Long runId;

    @Column(name = "query_no", nullable = false)
    private int queryNo;

    @Column(name = "query_text", nullable = false)
    private String queryText;

    @Enumerated(EnumType.STRING)
    @Column(name = "phase", nullable = false)
    private Phase phase;

    @Column(name = "p50_ms", nullable = false)
    private double p50Ms;

    @Column(name = "p95_ms", nullable = false)
    private double p95Ms;

    @Column(name = "explain_plan")
    private String explainPlan;

    @Column(name = "error")
    private String error;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public int getQueryNo() { return queryNo; }
    public void setQueryNo(int queryNo) { this.queryNo = queryNo; }
    public String getQueryText() { return queryText; }
    public void setQueryText(String queryText) { this.queryText = queryText; }
    public Phase getPhase() { return phase; }
    public void setPhase(Phase phase) { this.phase = phase; }
    public double getP50Ms() { return p50Ms; }
    public void setP50Ms(double p50Ms) { this.p50Ms = p50Ms; }
    public double getP95Ms() { return p95Ms; }
    public void setP95Ms(double p95Ms) { this.p95Ms = p95Ms; }
    public String getExplainPlan() { return explainPlan; }
    public void setExplainPlan(String explainPlan) { this.explainPlan = explainPlan; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
