package com.example.rehearsal.executor;

import com.example.rehearsal.analyzer.SqlStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class MigrationExecutor {
    private final int timeoutSeconds;

    public MigrationExecutor(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Runs statements in order and stops at the first failure. */
    public ExecutionResult execute(Connection c, List<SqlStatement> statements) {
        long start = System.nanoTime();
        String error = null;
        for (int i = 0; i < statements.size() && error == null; i++) {
            try (Statement st = c.createStatement()) {
                st.setQueryTimeout(timeoutSeconds);
                st.execute(statements.get(i).text());
            } catch (SQLException e) {
                error = "Statement " + (i + 1) + " failed: " + e.getMessage();
            }
        }
        return new ExecutionResult((System.nanoTime() - start) / 1_000_000, error);
    }
}
