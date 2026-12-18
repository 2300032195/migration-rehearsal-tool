package com.example.rehearsal.report;

/** Advice for problems that are found by measuring (static rules carry their own advice). */
public class SuggestionService {
    public String forFailedMigration() {
        return "Fix the failing statement and rehearse again. Production must not receive this script.";
    }

    public String forBrokenQuery() {
        return "Deploy application code that no longer depends on the old schema before running this migration.";
    }

    public String forRegression() {
        return "Compare the EXPLAIN plans and keep or add the indexes this query needs.";
    }

    public String forBlocking() {
        return "Use ALGORITHM=INSTANT or INPLACE with LOCK=NONE, batch data changes, or use gh-ost.";
    }
}
