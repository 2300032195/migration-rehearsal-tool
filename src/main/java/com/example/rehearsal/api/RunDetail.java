package com.example.rehearsal.api;

import com.example.rehearsal.domain.RunStatus;
import com.example.rehearsal.model.Verdict;
import java.time.LocalDateTime;
import java.util.List;

public record RunDetail(long id, RunStatus status, Verdict verdict, LocalDateTime startedAt, Long durationMs,
                        Long migrationMs, Long maxBlockedMs, String errorMessage, String migrationScript,
                        List<FindingView> findings, List<QueryComparison> queries) { }
