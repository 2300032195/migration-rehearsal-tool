package com.example.rehearsal.analyzer;

import com.example.rehearsal.model.FindingData;
import java.util.ArrayList;
import java.util.List;

public class StaticAnalyzer {
    private final List<RiskRule> rules;

    public StaticAnalyzer(List<RiskRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** The default rule set. To add a rule, implement RiskRule and list it here. */
    public static StaticAnalyzer withDefaultRules(String sourceSchema) {
        return new StaticAnalyzer(List.of(
                new ForbiddenStatementRule(sourceSchema),
                new DropColumnRule(),
                new DropTableRule(),
                new ModifyColumnRule(),
                new RenameRule(),
                new NotNullWithoutDefaultRule(),
                new UnboundedDmlRule(),
                new AddIndexRule()));
    }

    public List<FindingData> analyze(List<SqlStatement> statements) {
        List<FindingData> findings = new ArrayList<>();
        for (SqlStatement statement : statements) {
            for (RiskRule rule : rules) {
                rule.check(statement).ifPresent(findings::add);
            }
        }
        return findings;
    }
}
