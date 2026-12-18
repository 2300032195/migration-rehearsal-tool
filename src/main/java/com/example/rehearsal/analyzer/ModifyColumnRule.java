package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.Severity;

public class ModifyColumnRule extends PatternRule {
    public ModifyColumnRule() {
        super("^ALTER TABLE .*\\b(MODIFY|CHANGE)\\b",
                Severity.HIGH,
                "Changing a column definition may rebuild the table, block writes or lose data.",
                "Add a new column, backfill it in small batches, switch the application, then drop the old column. Or use gh-ost or pt-online-schema-change.");
    }
}
