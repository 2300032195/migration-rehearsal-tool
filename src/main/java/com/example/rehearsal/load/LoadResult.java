package com.example.rehearsal.load;

public record LoadResult(long operations, long maxLatencyMs, long errors, String firstError) { }
