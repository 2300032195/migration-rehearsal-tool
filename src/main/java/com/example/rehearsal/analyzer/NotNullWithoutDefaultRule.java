package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class NotNullWithoutDefaultRule extends PatternRule {
    public NotNullWithoutDefaultRule() {
        super("^ALTER TABLE .*\\bADD (?!(INDEX|KEY|UNIQUE|CONSTRAINT|PRIMARY|FOREIGN)\\b)(?![^,]*\\bDEFAULT\\b)[^,]*\\bNOT NULL\\b",
                Severity.MEDIUM,
                "Adding a NOT NULL column without a DEFAULT can break existing INSERT statements.",
                "Add the column as NULL or give it a DEFAULT.");
    }
}
