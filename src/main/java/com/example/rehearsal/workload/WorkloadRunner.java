package com.example.rehearsal.workload;

import com.example.rehearsal.analyzer.SqlStatement;
import com.example.rehearsal.model.Phase;
import com.example.rehearsal.model.QueryResult;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WorkloadRunner {
    private final int iterations;
    private final int timeoutSeconds;

    public WorkloadRunner(int iterations, int timeoutSeconds) {
        this.iterations = iterations;
        this.timeoutSeconds = timeoutSeconds;
    }

    public List<QueryResult> run(Connection c, List<SqlStatement> queries, Phase phase) {
        List<QueryResult> results = new ArrayList<>();
        for (int i = 0; i < queries.size(); i++) {
            results.add(measure(c, i + 1, queries.get(i).text(), phase));
        }
        return results;
    }

    private QueryResult measure(Connection c, int number, String sql, Phase phase) {
        try (Statement st = c.createStatement()) {
            st.setQueryTimeout(timeoutSeconds);
            consume(st, sql); // warm-up run, not measured
            double[] times = new double[iterations];
            for (int i = 0; i < iterations; i++) {
                long start = System.nanoTime();
                consume(st, sql);
                times[i] = (System.nanoTime() - start) / 1_000_000.0;
            }
            Arrays.sort(times);
            return new QueryResult(number, sql, phase, percentile(times, 50), percentile(times, 95),
                    explain(st, sql), null);
        } catch (SQLException e) {
            return new QueryResult(number, sql, phase, 0, 0, null, e.getMessage());
        }
    }

    private void consume(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                // read every row so that transfer time is included
            }
        }
    }

    private String explain(Statement st, String sql) throws SQLException {
        StringBuilder plan = new StringBuilder();
        try (ResultSet rs = st.executeQuery("EXPLAIN " + sql)) {
            ResultSetMetaData meta = rs.getMetaData();
            while (rs.next()) {
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    plan.append(meta.getColumnLabel(i)).append('=').append(rs.getString(i)).append(' ');
                }
                plan.append('\n');
            }
        }
        return plan.toString().trim();
    }

    /** Nearest-rank percentile of an already sorted array. */
    public static double percentile(double[] sorted, int percent) {
        int rank = (int) Math.ceil(percent / 100.0 * sorted.length);
        return sorted[Math.max(0, rank - 1)];
    }
}
