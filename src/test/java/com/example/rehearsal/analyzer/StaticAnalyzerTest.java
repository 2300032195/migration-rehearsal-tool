package com.example.rehearsal.analyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.rehearsal.model.FindingData;
import com.example.rehearsal.model.Severity;
import java.util.List;
import org.junit.jupiter.api.Test;

class StaticAnalyzerTest {
    private final StaticAnalyzer analyzer = StaticAnalyzer.withDefaultRules("shop_source");

    private List<FindingData> analyze(String sql) {
        return analyzer.analyze(SqlSplitter.split(sql));
    }

    private boolean has(List<FindingData> findings, String rule) {
        return findings.stream().anyMatch(f -> f.ruleName().equals(rule));
    }

    @Test
    void addingNullableColumnHasNoFindings() {
        assertTrue(analyze("ALTER TABLE customers ADD COLUMN nickname VARCHAR(50) NULL;").isEmpty());
    }

    @Test
    void dropColumnIsHigh() {
        List<FindingData> f = analyze("ALTER TABLE customers DROP COLUMN phone;");
        assertTrue(has(f, "DropColumnRule"));
        assertEquals(Severity.HIGH, f.get(0).severity());
    }

    @Test
    void dropColumnWithoutColumnKeywordIsDetected() {
        assertTrue(has(analyze("ALTER TABLE customers DROP phone"), "DropColumnRule"));
    }

    @Test
    void dropIndexIsNotDropColumn() {
        assertTrue(analyze("ALTER TABLE customers DROP INDEX uk_customers_email").isEmpty());
        assertTrue(analyze("ALTER TABLE customers ALTER COLUMN phone DROP DEFAULT").isEmpty());
    }

    @Test
    void dropAndTruncateTable() {
        assertTrue(has(analyze("DROP TABLE orders"), "DropTableRule"));
        assertTrue(has(analyze("TRUNCATE TABLE orders"), "DropTableRule"));
    }

    @Test
    void modifyAndChangeColumn() {
        assertTrue(has(analyze("ALTER TABLE orders MODIFY COLUMN total DECIMAL(14,2)"), "ModifyColumnRule"));
        assertTrue(has(analyze("ALTER TABLE orders CHANGE total amount DECIMAL(14,2)"), "ModifyColumnRule"));
    }

    @Test
    void renameIsDetected() {
        assertTrue(has(analyze("RENAME TABLE orders TO orders_old"), "RenameRule"));
        assertTrue(has(analyze("ALTER TABLE orders RENAME COLUMN total TO amount"), "RenameRule"));
    }

    @Test
    void notNullColumnNeedsDefault() {
        assertTrue(has(analyze("ALTER TABLE orders ADD COLUMN note VARCHAR(5) NOT NULL"), "NotNullWithoutDefaultRule"));
        assertTrue(analyze("ALTER TABLE orders ADD COLUMN note VARCHAR(5) NOT NULL DEFAULT ''").isEmpty());
    }

    @Test
    void updateAndDeleteWithoutWhere() {
        assertTrue(has(analyze("UPDATE orders SET status = 'X'"), "UnboundedDmlRule"));
        assertTrue(has(analyze("DELETE FROM orders"), "UnboundedDmlRule"));
        assertTrue(analyze("DELETE FROM orders WHERE id < 10").isEmpty());
    }

    @Test
    void whereInsideSubqueryDoesNotCount() {
        assertTrue(has(analyze("UPDATE orders SET total = (SELECT 1 FROM customers WHERE id = 1)"),
                "UnboundedDmlRule"));
    }

    @Test
    void forbiddenStatementsAreBlockers() {
        assertEquals(Severity.BLOCKER, analyze("USE shop_source").get(0).severity());
        assertTrue(has(analyze("GRANT ALL ON *.* TO 'x'@'%'"), "ForbiddenStatementRule"));
        assertTrue(has(analyze("DROP DATABASE shop_source"), "ForbiddenStatementRule"));
        assertTrue(has(analyze("SET GLOBAL max_connections = 1"), "ForbiddenStatementRule"));
        assertTrue(has(analyze("DELETE FROM `shop_source`.orders WHERE id = 1"), "ForbiddenStatementRule"));
        assertTrue(has(analyze("SELECT * FROM orders INTO OUTFILE '/tmp/x'"), "ForbiddenStatementRule"));
    }

    @Test
    void textInsideStringLiteralsIsIgnored() {
        assertTrue(analyze("INSERT INTO notes (body) VALUES ('please DROP COLUMN x and USE shop_source.')")
                .isEmpty());
    }

    @Test
    void addIndexIsLow() {
        List<FindingData> f = analyze("CREATE INDEX idx_x ON orders (status)");
        assertEquals(Severity.LOW, f.get(0).severity());
    }
}
