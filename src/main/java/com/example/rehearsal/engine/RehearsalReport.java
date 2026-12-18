package com.example.rehearsal.engine;

import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.QueryResult;
import com.example.rehearsal.model.Verdict;
import java.util.List;

public record RehearsalReport(Verdict verdict, List<FindingData> findings, List<QueryResult> metrics,
                              long migrationMs, long maxBlockedMs) { }
