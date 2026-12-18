package com.example.rehearsal.api;

import com.example.rehearsal.domain.RunStatus;
import com.example.rehearsal.model.Verdict;
import java.time.LocalDateTime;

public record RunSummary(long id, RunStatus status, Verdict verdict, LocalDateTime startedAt, Long durationMs) { }
