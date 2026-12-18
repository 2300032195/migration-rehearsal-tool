package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.FindingData;
import java.util.Optional;

/** Strategy interface: each implementation detects one kind of risk. */
public interface RiskRule {
    Optional<FindingData> check(SqlStatement statement);
}
