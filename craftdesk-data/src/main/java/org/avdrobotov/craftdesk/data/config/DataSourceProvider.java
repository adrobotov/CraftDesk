package org.avdrobotov.craftdesk.data.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import javax.sql.DataSource;
import java.util.Properties;
import java.nio.file.Path;

/**
 * Connection pool provider for Firebird via HikariCP.
 * Loads parameters from .env, fails fast if missing.
 */
public final class DataSourceProvider {

    private static HikariDataSource ds;

    private DataSourceProvider() {}

    public static synchronized DataSource get() {
        if (ds == null || ds.isClosed()) {
            HikariConfig cfg = new HikariConfig();

            String host = getConfigValue("FB_HOST", "localhost");
            String port = getConfigValue("FB_PORT", "3050");
            String database = getConfigValue("FB_DATABASE", "c:/db/workshop.fdb");
            String username = getConfigValue("FB_USERNAME", "sysdba");
            String password = getConfigValue("FB_PASSWORD", "");
            if (password.isEmpty()) {
                throw new IllegalStateException("FB_PASSWORD is not set in .env. Copy .env.example and set your password.");
            }
            int portNum = Integer.parseInt(port);
            // For local Windows paths (e.g., c:/db/workshop.fdb), connect directly without host:port
            // to avoid colon in drive letter conflicting with port in JDBC URL
            if (database.matches("^[a-zA-Z]:[/\\\\].*")) {
                cfg.setJdbcUrl(String.format("jdbc:firebirdsql:%s", database));
            } else {
                cfg.setJdbcUrl(String.format("jdbc:firebirdsql://%s:%d/%s", host, portNum, database));
            }
            cfg.setUsername(username);
            cfg.setPassword(password);

            cfg.setMaximumPoolSize(10);
            cfg.setMinimumIdle(2);
            cfg.setConnectionTimeout(10_000);
            cfg.setIdleTimeout(300_000);
            cfg.setMaxLifetime(600_000);
            cfg.setTransactionIsolation("TRANSACTION_READ_COMMITTED");
            cfg.addDataSourceProperty("cachePrepStmts", "true");
            cfg.addDataSourceProperty("prepStmtCacheSize", "250");
            cfg.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
            // Database character set: WIN1251
            cfg.addDataSourceProperty("encoding", "WIN1251");

            ds = new HikariDataSource(cfg);
        }
        return ds;
    }

    private static String getConfigValue(String key, String defaultValue) {
        Properties props = loadEnv();
        return props.getProperty(key, defaultValue);
    }

    private static Properties loadEnv() {
        Properties props = new Properties();
        Path envPath = findEnvFile();
        if (envPath == null) {
            throw new IllegalStateException(
                ".env not found. Copy .env.example to the project root and set your database credentials.");
        }
        try (InputStream is = java.nio.file.Files.newInputStream(envPath)) {
            for (String line : java.nio.file.Files.readAllLines(envPath)) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) {
                    int idx = line.indexOf('=');
                    if (idx > 0) {
                        props.put(line.substring(0, idx).trim(), line.substring(idx + 1).trim());
                    }
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read .env: " + e.getMessage(), e);
        }
        return props;
    }

    /**
     * Find .env by walking up from user.dir.
     */
    private static Path findEnvFile() {
        Path start = Path.of(System.getProperty("user.dir"));
        Path current = start;
        while (true) {
            Path candidate = current.resolve(".env");
            if (java.nio.file.Files.exists(candidate)) {
                return candidate;
            }
            Path parent = current.getParent();
            if (parent == null || parent.equals(current)) {
                break;
            }
            current = parent;
        }
        return null;
    }

    public static void close() {
        if (ds != null && !ds.isClosed()) {
            ds.close();
        }
    }
}
