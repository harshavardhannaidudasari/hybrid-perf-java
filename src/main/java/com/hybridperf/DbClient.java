package com.hybridperf;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Minimal JDBC wrapper for the DB load-testing scenario - same
 * sqlite/postgres/mysql-swappable-via-config design as hybrid-db-java's
 * DbClient, trimmed down to just what a load test needs (execute + close).
 * Not a dependency on hybrid-db-java (separate repo, not published to a
 * registry) - deliberately duplicated here to keep this project
 * self-contained.
 */
public class DbClient implements AutoCloseable {

    private final Connection connection;

    public DbClient() {
        try {
            this.connection = DriverManager.getConnection(jdbcUrl(), connectionProperties());
        } catch (SQLException e) {
            throw new RuntimeException("connect failed", e);
        }
    }

    public void execute(String sql, Object... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            statement.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("execute failed: " + sql, e);
        }
    }

    public boolean queryHasRow(String sql, Object... params) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                statement.setObject(i + 1, params[i]);
            }
            try (var resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException e) {
            throw new RuntimeException("query failed: " + sql, e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private static Properties connectionProperties() {
        Properties props = new Properties();
        if (!"sqlite".equals(PerfConfig.DB_ENGINE)) {
            props.setProperty("user", PerfConfig.DB_USER);
            props.setProperty("password", PerfConfig.DB_PASSWORD);
        }
        if ("mysql".equals(PerfConfig.DB_ENGINE)) {
            props.setProperty("allowPublicKeyRetrieval", "true");
            props.setProperty("useSSL", "false");
        }
        return props;
    }

    private static String jdbcUrl() {
        return switch (PerfConfig.DB_ENGINE) {
            case "sqlite" -> "jdbc:sqlite:" + PerfConfig.DB_SQLITE_PATH;
            case "postgres" -> "jdbc:postgresql://" + PerfConfig.DB_HOST + ":" + PerfConfig.DB_PORT + "/" + PerfConfig.DB_DATABASE;
            case "mysql" -> "jdbc:mysql://" + PerfConfig.DB_HOST + ":" + PerfConfig.DB_PORT + "/" + PerfConfig.DB_DATABASE;
            default -> throw new IllegalStateException("Unknown HYBRID_DB_ENGINE: " + PerfConfig.DB_ENGINE);
        };
    }

    public static String createUsersTableSql() {
        return switch (PerfConfig.DB_ENGINE) {
            case "postgres" -> "CREATE TABLE users (id SERIAL PRIMARY KEY, name TEXT NOT NULL, email TEXT NOT NULL)";
            case "mysql" -> "CREATE TABLE users (id INT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(255) NOT NULL, email VARCHAR(255) NOT NULL)";
            default -> "CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, email TEXT NOT NULL)";
        };
    }
}
