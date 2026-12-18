package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class RenameRule extends PatternRule {
    public RenameRule() {
        super("^RENAME TABLE\\b|^ALTER TABLE .*\\bRENAME\\b(?! (INDEX|KEY)\\b)",
                Severity.HIGH,
                "Renaming breaks applications that still use the old name.",
                "Use expand and contract: add the new name, move the application over, then remove the old one.");
    }
}
