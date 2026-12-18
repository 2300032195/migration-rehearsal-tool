package com.example.rehearsal.load;

import com.example.rehearsal.engine.EngineSettings;
import com.example.rehearsal.sandbox.SandboxManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Background traffic: primary-key reads, and no-op updates (SET id = id) that take
 * real row locks without changing any data. Only tables with one integer primary key are used.
 */
public class LoadSimulator implements AutoCloseable {
    private record Target(String table, String key, long maxId) { }

    private final SandboxManager sandbox;
    private final EngineSettings settings;
    private final String schema;
    private final AtomicLong operations = new AtomicLong();
    private final AtomicLong errors = new AtomicLong();
    private final AtomicLong maxLatencyNanos = new AtomicLong();
    private final AtomicReference<String> firstError = new AtomicReference<>();
    private volatile boolean running;
    private volatile boolean measuring;
    private volatile long measureStart;
    private ExecutorService pool;

    public LoadSimulator(SandboxManager sandbox, EngineSettings settings, String schema) {
        this.sandbox = sandbox;
        this.settings = settings;
        this.schema = schema;
    }

    public void start() throws SQLException {
        List<Target> targets = findTargets();
        if (targets.isEmpty() || settings.loadThreads() <= 0) {
            return;
        }
        running = true;
        pool = Executors.newFixedThreadPool(settings.loadThreads());
        for (int i = 0; i < settings.loadThreads(); i++) {
            pool.submit(() -> work(targets));
        }
    }

    /** Only operations finishing after this call are counted. */
    public void startMeasuring() {
        measureStart = System.nanoTime();
        measuring = true;
    }

    public LoadResult stop() {
        close();
        return new LoadResult(operations.get(), maxLatencyNanos.get() / 1_000_000,
                errors.get(), firstError.get());
    }

    private void work(List<Target> targets) {
        try (Connection c = sandbox.connect(schema)) {
            while (running) {
                Target t = targets.get(ThreadLocalRandom.current().nextInt(targets.size()));
                long id = ThreadLocalRandom.current().nextLong(1, t.maxId() + 1);
                long start = System.nanoTime();
                String error = null;
                try {
                    execute(c, t, id);
                } catch (SQLException e) {
                    error = e.getMessage();
                }
                long end = System.nanoTime();
                if (measuring && end >= measureStart) {
                    operations.incrementAndGet();
                    maxLatencyNanos.accumulateAndGet(end - start, Math::max);
                    if (error != null) {
                        errors.incrementAndGet();
                        firstError.compareAndSet(null, error);
                    }
                }
                Thread.sleep(5);
            }
        } catch (SQLException e) {
            errors.incrementAndGet();
            firstError.compareAndSet(null, e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void execute(Connection c, Target t, long id) throws SQLException {
        String table = SandboxManager.quote(t.table());
        String key = SandboxManager.quote(t.key());
        boolean write = ThreadLocalRandom.current().nextInt(5) == 0;
        String sql = write
                ? "UPDATE " + table + " SET " + key + " = " + key + " WHERE " + key + " = ?"
                : "SELECT * FROM " + table + " WHERE " + key + " = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setQueryTimeout(settings.statementTimeoutSeconds());
            ps.setLong(1, id);
            ps.execute();
        }
    }

    private List<Target> findTargets() throws SQLException {
        List<Target> targets = new ArrayList<>();
        try (Connection c = sandbox.connect(schema); Statement st = c.createStatement()) {
            for (String table : sandbox.tables(c, schema)) {
                List<String> keys = new ArrayList<>();
                List<String> types = new ArrayList<>();
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT column_name, data_type FROM information_schema.columns "
                        + "WHERE table_schema = ? AND table_name = ? AND column_key = 'PRI'")) {
                    ps.setString(1, schema);
                    ps.setString(2, table);
                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            keys.add(rs.getString(1));
                            types.add(rs.getString(2));
                        }
                    }
                }
                if (keys.size() == 1 && types.get(0).toLowerCase().endsWith("int")) {
                    try (ResultSet rs = st.executeQuery("SELECT MAX(" + SandboxManager.quote(keys.get(0))
                            + ") FROM " + SandboxManager.quote(table))) {
                        rs.next();
                        long max = rs.getLong(1);
                        if (max > 0) {
                            targets.add(new Target(table, keys.get(0), max));
                        }
                    }
                }
            }
        }
        return targets;
    }

    @Override
    public void close() {
        running = false;
        if (pool == null) {
            return;
        }
        pool.shutdown();
        try {
            if (!pool.awaitTermination(settings.statementTimeoutSeconds() + 10L, TimeUnit.SECONDS)) {
                pool.shutdownNow();
            }
        } catch (InterruptedException e) {
            pool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
