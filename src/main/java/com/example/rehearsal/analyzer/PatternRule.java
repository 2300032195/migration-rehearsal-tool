package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Severity;
import java.util.Optional;
import java.util.regex.Pattern;

/** Base class for rules that can be written as a regular expression. */
public abstract class PatternRule implements RiskRule {
    private final Pattern pattern;
    private final Severity severity;
    private final String message;
    private final String suggestion;

    protected PatternRule(String regex, Severity severity, String message, String suggestion) {
        this.pattern = Pattern.compile(regex);
        this.severity = severity;
        this.message = message;
        this.suggestion = suggestion;
    }

    @Override
    public Optional<FindingData> check(SqlStatement s) {
        if (!pattern.matcher(s.normalized()).find()) {
            return Optional.empty();
        }
        String shortSql = s.normalized().length() > 200 ? s.normalized().substring(0, 200) + "..." : s.normalized();
        return Optional.of(new FindingData(getClass().getSimpleName(), severity,
                message + " Statement: " + shortSql, suggestion));
    }
}
