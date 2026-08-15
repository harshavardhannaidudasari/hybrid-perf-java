package com.hybridperf;

/**
 * Every setting has a HYBRID_PERF_* env var override, same convention as the
 * hybrid-api-* and hybrid-db-* sibling projects. The HTTP scenario's target
 * reuses HYBRID_API_BASE_URL (same variable name as hybrid-api-*, since this
 * is meant to load-test the same kind of target); the DB scenario reuses the
 * exact HYBRID_DB_* variable names from hybrid-db-*.
 */
public final class PerfConfig {

    public static final String HTTP_TARGET_URL = env("HYBRID_API_BASE_URL", "https://dummyjson.com");
    public static final String HTTP_TARGET_PATH = env("HYBRID_PERF_HTTP_PATH", "/products/1");

    public static final String DB_ENGINE = env("HYBRID_DB_ENGINE", "sqlite");
    public static final String DB_SQLITE_PATH = env("HYBRID_DB_SQLITE_PATH", "hybrid-perf-test.sqlite");
    public static final String DB_HOST = env("HYBRID_DB_HOST", "localhost");
    public static final String DB_PORT = env("HYBRID_DB_PORT", defaultPortFor(DB_ENGINE));
    public static final String DB_DATABASE = env("HYBRID_DB_NAME", "hybriddb");
    public static final String DB_USER = env("HYBRID_DB_USER", "hybriddb");
    public static final String DB_PASSWORD = env("HYBRID_DB_PASSWORD", "hybriddb");

    public static final int VIRTUAL_USERS = Integer.parseInt(env("HYBRID_PERF_VIRTUAL_USERS", "10"));
    public static final int DURATION_SECONDS = Integer.parseInt(env("HYBRID_PERF_DURATION_SECONDS", "5"));
    public static final double THRESHOLD_P95_MS = Double.parseDouble(env("HYBRID_PERF_THRESHOLD_P95_MS", "2000"));
    public static final double THRESHOLD_ERROR_RATE_PCT = Double.parseDouble(env("HYBRID_PERF_THRESHOLD_ERROR_RATE_PCT", "5"));

    private PerfConfig() {
    }

    private static String defaultPortFor(String engine) {
        return switch (engine) {
            case "postgres" -> "5432";
            case "mysql" -> "3306";
            default -> "";
        };
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            String prop = System.getProperty(key);
            return (prop == null || prop.isBlank()) ? fallback : prop;
        }
        return value;
    }
}
