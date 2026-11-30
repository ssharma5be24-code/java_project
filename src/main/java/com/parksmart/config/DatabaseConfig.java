package com.parksmart.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Properties;

/**
 * Reads the database settings and builds the HikariCP connection pool.
 * <p>
 * Settings come from {@code db.properties} on the classpath
 * ({@code src/main/resources/db.properties}); if that file is missing, from the
 * environment variables {@code PARKSMART_DB_URL}, {@code PARKSMART_DB_USER} and
 * {@code PARKSMART_DB_PASSWORD}.
 * <p>
 * Why a pool? Opening a MySQL connection costs a TCP handshake plus authentication.
 * The pool keeps a few connections open and lends them out, so each request only pays
 * for borrowing one.
 */
public final class DatabaseConfig {

    public static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/parksmart?serverTimezone=Asia/Kolkata&useUnicode=true&characterEncoding=UTF-8";

    private final String url;
    private final String user;
    private final String password;
    private final int maxPoolSize;
    private final ZoneId zone;

    public DatabaseConfig(String url, String user, String password, int maxPoolSize, ZoneId zone) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.maxPoolSize = maxPoolSize;
        this.zone = zone;
    }

    /** Loads {@code resourceName} from the classpath, falling back to environment variables. */
    public static DatabaseConfig load(String resourceName, String envPrefix) {
        Properties p = new Properties();
        try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + resourceName, e);
        }
        String url = firstNonBlank(p.getProperty("db.url"), System.getenv(envPrefix + "_URL"), DEFAULT_URL);
        String user = firstNonBlank(p.getProperty("db.user"), System.getenv(envPrefix + "_USER"), "parksmart");
        String password = firstNonBlank(p.getProperty("db.password"), System.getenv(envPrefix + "_PASSWORD"), "");
        int pool = Integer.parseInt(firstNonBlank(p.getProperty("db.pool.maxSize"), "10"));
        ZoneId zone = ZoneId.of(firstNonBlank(p.getProperty("app.timezone"), "Asia/Kolkata"));
        return new DatabaseConfig(url, user, password, pool, zone);
    }

    /** Application configuration: {@code db.properties} / {@code PARKSMART_DB_*}. */
    public static DatabaseConfig load() {
        return load("db.properties", "PARKSMART_DB");
    }

    public HikariDataSource createDataSource() {
        HikariConfig hc = new HikariConfig();
        hc.setPoolName("ParkSmartPool");
        hc.setJdbcUrl(url);
        hc.setUsername(user);
        hc.setPassword(password);
        hc.setDriverClassName("com.mysql.cj.jdbc.Driver");
        hc.setMaximumPoolSize(maxPoolSize);
        hc.setMinimumIdle(Math.min(2, maxPoolSize));
        // Fail a request after 5 s instead of hanging when MySQL is down.
        hc.setConnectionTimeout(5_000);
        // Do not fail web-app startup if MySQL is down; requests show a friendly error instead.
        hc.setInitializationFailTimeout(-1);
        // READ COMMITTED: every statement sees the latest committed data and InnoDB takes no
        // gap locks, which avoids deadlocks between concurrent first-time vehicle inserts.
        // Correctness of slot allocation comes from the conditional UPDATE + unique keys.
        hc.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
        // Make SQL functions like NOW() agree with the application clock.
        hc.setConnectionInitSql("SET time_zone = '" + zone.getRules().getOffset(Instant.now()).getId()
                .replace("Z", "+00:00") + "'");
        hc.addDataSourceProperty("cachePrepStmts", "true");
        hc.addDataSourceProperty("prepStmtCacheSize", "100");
        hc.addDataSourceProperty("useServerPrepStmts", "true");
        return new HikariDataSource(hc);
    }

    public ZoneId getZone() {
        return zone;
    }

    public String getUrl() {
        return url;
    }

    public String getUser() {
        return user;
    }

    String getPassword() {
        return password;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
