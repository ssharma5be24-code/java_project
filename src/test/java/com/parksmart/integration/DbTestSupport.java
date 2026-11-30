package com.parksmart.integration;

import com.parksmart.config.DatabaseConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Creates the {@code parksmart_test} database from the real {@code database/schema.sql}
 * and {@code seed.sql}, so the integration tests always run against the same schema as
 * the application. The DROP/CREATE DATABASE and USE lines are skipped; tables are
 * dropped and recreated inside the test database instead.
 */
final class DbTestSupport {

    private DbTestSupport() {
    }

    static DatabaseConfig config() {
        return DatabaseConfig.load("db-test.properties", "PARKSMART_TEST_DB");
    }

    /** Returns a pool, or null if MySQL is unreachable (tests are then skipped). */
    static HikariDataSource tryConnect() {
        DatabaseConfig cfg = config();
        if (cfg.getUrl().equals(DatabaseConfig.DEFAULT_URL)) {
            // never run destructive tests against the production database by accident
            return null;
        }
        HikariDataSource ds = cfg.createDataSource();
        try (Connection c = ds.getConnection()) {
            return ds;
        } catch (SQLException e) {
            System.err.println("[db tests] MySQL not reachable, skipping: " + e.getMessage());
            ds.close();
            return null;
        }
    }

    static void resetSchema(HikariDataSource ds) throws SQLException, IOException {
        try (Connection c = ds.getConnection(); Statement st = c.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS = 0");
            for (String t : List.of("payments", "parking_tickets", "parking_rates", "vehicles", "parking_slots", "parking_floors")) {
                st.execute("DROP TABLE IF EXISTS " + t);
            }
            st.execute("SET FOREIGN_KEY_CHECKS = 1");
            for (String sql : statements(Path.of("database/schema.sql"))) {
                st.execute(sql);
            }
            for (String sql : statements(Path.of("database/seed.sql"))) {
                st.execute(sql);
            }
        }
    }

    /** Splits a .sql file into statements (comments removed; skips database-level commands). */
    private static List<String> statements(Path file) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("--") || trimmed.isEmpty()) {
                continue;
            }
            int comment = line.indexOf(" -- ");
            sb.append(comment >= 0 ? line.substring(0, comment) : line).append('\n');
        }
        List<String> result = new ArrayList<>();
        for (String stmt : sb.toString().split(";\\s*\\n")) {
            String s = stmt.trim();
            String upper = s.toUpperCase();
            if (s.isEmpty() || upper.startsWith("DROP DATABASE") || upper.startsWith("CREATE DATABASE")
                    || upper.startsWith("USE ")) {
                continue;
            }
            result.add(s.endsWith(";") ? s.substring(0, s.length() - 1) : s);
        }
        return result;
    }
}
