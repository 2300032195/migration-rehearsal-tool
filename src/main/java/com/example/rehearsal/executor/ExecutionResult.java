package com.example.rehearsal.executor;

/** error is null when every statement succeeded. */
public record ExecutionResult(long durationMs, String error) { }
