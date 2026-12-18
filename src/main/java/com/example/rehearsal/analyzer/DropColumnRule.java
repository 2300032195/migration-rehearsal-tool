package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class DropColumnRule extends PatternRule {
    public DropColumnRule() {
        super("^ALTER TABLE .*\\bDROP (?!(INDEX|KEY|PRIMARY|FOREIGN|CONSTRAINT|CHECK|PARTITION|DEFAULT)\\b)",
                Severity.HIGH,
                "Dropping a column destroys data and can break queries.",
                "Stop reading and writing the column in the application first, then drop it in a later release.");
    }
}
