package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Severity;
import java.util.Optional;

/** UPDATE or DELETE without a WHERE clause of its own (a WHERE inside a subquery does not count). */
public class UnboundedDmlRule implements RiskRule {
    @Override
    public Optional<FindingData> check(SqlStatement s) {
        String sql = s.normalized();
        String previous;
        do {
            previous = sql;
            sql = sql.replaceAll("\\([^()]*\\)", " ");
        } while (!sql.equals(previous));
        boolean dml = sql.matches("(UPDATE|DELETE)\\b.*") || sql.matches("WITH\\b.*\\b(UPDATE|DELETE)\\b.*");
        if (!dml || sql.matches(".*\\bWHERE\\b.*")) {
            return Optional.empty();
        }
        return Optional.of(new FindingData("UnboundedDmlRule", Severity.HIGH,
                "UPDATE or DELETE without WHERE changes every row in one large transaction.",
                "Add a WHERE clause and process rows in small batches."));
    }
}
