package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Severity;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Statements that could reach outside the sandbox. They are never executed.
 * This is a second safety net: the real protection is the restricted MySQL user.
 */
public class ForbiddenStatementRule implements RiskRule {
    private static final Pattern FORBIDDEN = Pattern.compile(
            "^(USE|GRANT|REVOKE|SHUTDOWN|KILL|LOAD|INSTALL|UNINSTALL|FLUSH|RESET|PREPARE|EXECUTE|CALL)\\b"
            + "|^(CREATE|DROP|ALTER|RENAME) (USER|DATABASE|SCHEMA|ROLE)\\b"
            + "|\\bSET (GLOBAL|PERSIST|PERSIST_ONLY)\\b|@@(GLOBAL|PERSIST)\\b"
            + "|\\bINTO (OUTFILE|DUMPFILE)\\b");

    private final Pattern sourceReference;

    public ForbiddenStatementRule(String sourceSchema) {
        this.sourceReference = Pattern.compile(
                "(?<![\\w$])" + Pattern.quote(sourceSchema.toUpperCase(Locale.ROOT)) + "\\s*\\.");
    }

    @Override
    public Optional<FindingData> check(SqlStatement s) {
        if (!FORBIDDEN.matcher(s.normalized()).find() && !sourceReference.matcher(s.normalized()).find()) {
            return Optional.empty();
        }
        return Optional.of(new FindingData("ForbiddenStatementRule", Severity.BLOCKER,
                "Statement is not allowed in a rehearsal (it may act outside the sandbox).",
                "Remove USE, user/database administration and schema-qualified names."));
    }
}
