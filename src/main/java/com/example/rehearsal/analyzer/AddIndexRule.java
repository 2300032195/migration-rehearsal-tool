package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class AddIndexRule extends PatternRule {
    public AddIndexRule() {
        super("^CREATE (UNIQUE |FULLTEXT |SPATIAL )?INDEX\\b|^ALTER TABLE .*\\bADD (CONSTRAINT \\S+ )?(UNIQUE|INDEX|KEY|FULLTEXT|SPATIAL|PRIMARY|FOREIGN)\\b",
                Severity.LOW,
                "Building an index or constraint takes time and I/O on large tables.",
                "Run it during low traffic and consider ALGORITHM=INPLACE, LOCK=NONE where MySQL supports it.");
    }
}
