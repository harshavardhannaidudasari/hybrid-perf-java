package com.hybridperf;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Ready-made DB insert+select scenario for {@link LoadTestRunner}. Each
 * virtual user gets its own {@link DbClient} (its own JDBC connection) -
 * JDBC connections aren't thread-safe and must not be shared.
 */
public final class DbScenarios {

    private DbScenarios() {
    }

    public static Function<Integer, Supplier<Boolean>> insertAndSelect() {
        AtomicInteger uniqueSuffix = new AtomicInteger();
        return virtualUserIndex -> {
            DbClient db = new DbClient();
            return () -> {
                String email = "perf-" + virtualUserIndex + "-" + uniqueSuffix.incrementAndGet() + "@example.com";
                db.execute("INSERT INTO users (name, email) VALUES (?, ?)", "Load Test User", email);
                return db.queryHasRow("SELECT id FROM users WHERE email = ?", email);
            };
        };
    }
}
