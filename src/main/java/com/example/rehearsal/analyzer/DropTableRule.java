package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class DropTableRule extends PatternRule {
    public DropTableRule() {
        super("^(DROP TABLE|TRUNCATE)\\b|^ALTER TABLE .*\\b(DROP|TRUNCATE) PARTITION\\b",
                Severity.HIGH,
                "This permanently removes data.",
                "Back up the data. Rename the table and keep it for a while before dropping it.");
    }
}
