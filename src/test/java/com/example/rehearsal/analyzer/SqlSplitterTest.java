package com.example.rehearsal.analyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SqlSplitterTest {

    @Test
    void splitsOnSemicolons() {
        List<SqlStatement> s = SqlSplitter.split("SELECT 1; SELECT 2;");
        assertEquals(2, s.size());
        assertEquals("SELECT 2", s.get(1).text());
    }

    @Test
    void ignoresSemicolonsInsideStrings() {
        List<SqlStatement> s = SqlSplitter.split("INSERT INTO t VALUES ('a;b'); SELECT 1");
        assertEquals(2, s.size());
        assertEquals("INSERT INTO T VALUES ('')", s.get(0).normalized());
    }

    @Test
    void removesCommentsFromNormalizedText() {
        List<SqlStatement> s = SqlSplitter.split("-- DROP TABLE x\n# drop\n/* DROP TABLE y; */ SELECT 1;");
        assertEquals(1, s.size());
        assertEquals("SELECT 1", s.get(0).normalized());
    }

    @Test
    void executableCommentsAreAnalyzed() {
        List<SqlStatement> s = SqlSplitter.split("/*!50000 DROP TABLE customers */;");
        assertTrue(s.get(0).normalized().contains("DROP TABLE CUSTOMERS"));
    }

    @Test
    void handlesEscapedQuotes() {
        assertEquals(1, SqlSplitter.split("SELECT 'it''s; fine', 'a\\'b;c'").size());
    }

    @Test
    void rejectsDelimiterAndStoredPrograms() {
        assertThrows(IllegalArgumentException.class, () -> SqlSplitter.split("DELIMITER //\nSELECT 1//"));
        assertThrows(IllegalArgumentException.class,
                () -> SqlSplitter.split("CREATE TRIGGER t BEFORE INSERT ON x FOR EACH ROW SET NEW.a=1"));
    }

    @Test
    void rejectsUnclosedQuote() {
        assertThrows(IllegalArgumentException.class, () -> SqlSplitter.split("SELECT 'abc"));
    }

    @Test
    void emptyScriptGivesNoStatements() {
        assertTrue(SqlSplitter.split("  -- nothing\n ;; ").isEmpty());
    }
}
