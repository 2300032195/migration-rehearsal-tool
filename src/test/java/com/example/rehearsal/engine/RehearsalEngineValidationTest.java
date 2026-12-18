package com.example.rehearsal.engine;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Validation needs no database connection. */
class RehearsalEngineValidationTest {
    private final RehearsalEngine engine = new RehearsalEngine(
            new EngineSettings("jdbc:mysql://localhost:1/", "u", "p", "shop_source", 5, 1, 10, 1000, 1.5, 10));

    @Test
    void acceptsNormalInput() {
        assertDoesNotThrow(() -> engine.validate("ALTER TABLE a ADD COLUMN b INT NULL;", "SELECT * FROM a WHERE id = 1;"));
        assertDoesNotThrow(() -> engine.validate("ALTER TABLE a ADD COLUMN b INT NULL;", null));
    }

    @Test
    void rejectsEmptyMigration() {
        assertThrows(IllegalArgumentException.class, () -> engine.validate("  -- nothing", ""));
    }

    @Test
    void rejectsNonSelectWorkload() {
        assertThrows(IllegalArgumentException.class, () -> engine.validate("SELECT 1", "DELETE FROM a WHERE id = 1"));
        assertThrows(IllegalArgumentException.class, () -> engine.validate("SELECT 1", "SELECT * FROM a FOR UPDATE"));
        assertThrows(IllegalArgumentException.class, () -> engine.validate("SELECT 1", "SELECT * FROM shop_source.a"));
    }
}
