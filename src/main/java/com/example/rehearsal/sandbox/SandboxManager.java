package com.example.rehearsal.sandbox;

import com.example.rehearsal.engine.EngineSettings;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Creates, fills and deletes temporary schemas using the restricted sandbox account. */
public class SandboxManager {
    public static final String PREFIX = "rehearsal_";
    private final EngineSettings settings;

    public SandboxManager(EngineSettings settings) {
        this.settings = settings;
    }

    public Connection connect(String schema) throws SQLException {
        Connection c = DriverManager.getConnection(settings.jdbcUrl(), settings.username(), settings.password());
        if (schema != null) {
            c.setCatalog(schema);
        }
        return c;
    }

    public static String newSchemaName() {
        return PREFIX + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public static String quote(String identifier) {
        return "`" + identifier.replace("`", "``") + "`";
    }

    /** Copies tables, indexes, foreign keys and data. Views, triggers and routines are not copied. */
    public void create(String schema) throws SQLException {
        requireSandboxName(schema);
        try (Connection c = connect(null); Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE " + quote(schema));
            List<String> tables = tables(c, settings.sourceSchema());
            if (tables.isEmpty()) {
                throw new SQLException("Source schema '" + settings.sourceSchema() + "' has no tables");
            }
            st.execute("USE " + quote(schema));
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            st.execute("SET SESSION FOREIGN_KEY_CHECKS = 0");
            for (String table : tables) {
                String source = quote(settings.sourceSchema()) + "." + quote(table);
                String ddl;
                try (ResultSet rs = st.executeQuery("SHOW CREATE TABLE " + source)) {
                    rs.next();
                    ddl = rs.getString(2);
                }
                st.execute(ddl);
                String columns = String.join(",", insertableColumns(c, table));
                st.executeUpdate("INSERT INTO " + quote(table) + " (" + columns + ") SELECT "
                        + columns + " FROM " + source);
                st.execute("ANALYZE TABLE " + quote(table));
            }
        }
    }

    public List<String> tables(Connection c, String schema) throws SQLException {
        return strings(c, "SELECT table_name FROM information_schema.tables "
                + "WHERE table_schema = ? AND table_type = 'BASE TABLE' ORDER BY table_name", schema);
    }

    /** Generated columns are skipped because MySQL calculates them itself. */
    private List<String> insertableColumns(Connection c, String table) throws SQLException {
        List<String> names = strings(c, "SELECT column_name FROM information_schema.columns "
                + "WHERE table_schema = ? AND table_name = ? AND extra NOT LIKE '%VIRTUAL GENERATED%' "
                + "AND extra NOT LIKE '%STORED GENERATED%' ORDER BY ordinal_position",
                settings.sourceSchema(), table);
        return names.stream().map(SandboxManager::quote).toList();
    }

    private List<String> strings(Connection c, String sql, String... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<String> out = new ArrayList<>();
                while (rs.next()) {
                    out.add(rs.getString(1));
                }
                return out;
            }
        }
    }

    public void drop(String schema) throws SQLException {
        requireSandboxName(schema);
        try (Connection c = connect(null); Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + quote(schema));
        }
    }

    /** Removes sandboxes left behind if the application was stopped during a rehearsal. */
    public void dropLeftovers() throws SQLException {
        List<String> names;
        try (Connection c = connect(null)) {
            names = strings(c, "SELECT schema_name FROM information_schema.schemata WHERE schema_name LIKE ?",
                    "rehearsal\\_%");
        }
        for (String name : names) {
            if (name.matches(PREFIX + "[a-z0-9]+")) { // only schemas that this tool could have created
                drop(name);
            }
        }
    }

    private static void requireSandboxName(String schema) {
        if (!schema.matches(PREFIX + "[a-z0-9]+")) {
            throw new IllegalArgumentException("Not a sandbox schema: " + schema);
        }
    }
}
