package com.hybridperf;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Generic concurrent load-test engine, meant to be imported by other
 * projects the same way ApiClient/DbClient are - point it at any "one
 * iteration" scenario (an HTTP call, a DB query, anything returning
 * true/false for success) and it drives it with N concurrent virtual users
 * for a fixed duration, then reports throughput, latency percentiles, and a
 * configurable pass/fail verdict.
 *
 * {@code scenarioFactory} is called once per virtual user (not once per
 * iteration) so each virtual user can own its own resources - e.g. its own
 * DB connection, since JDBC connections aren't thread-safe and must not be
 * shared across virtual users.
 */
public final class LoadTestRunner {

    private LoadTestRunner() {
    }

    public static LoadTestResult run(int virtualUsers, Duration duration,
                                      Function<Integer, Supplier<Boolean>> scenarioFactory) {
        return run(virtualUsers, duration, PerfConfig.THRESHOLD_P95_MS, PerfConfig.THRESHOLD_ERROR_RATE_PCT, scenarioFactory);
    }

    public static LoadTestResult run(int virtualUsers, Duration duration,
                                      double thresholdP95Ms, double thresholdErrorRatePct,
                                      Function<Integer, Supplier<Boolean>> scenarioFactory) {
        long endAtNanos = System.nanoTime() + duration.toNanos();
        ConcurrentLinkedQueue<Long> latenciesMs = new ConcurrentLinkedQueue<>();
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger failureCount = new AtomicInteger();

        ExecutorService pool = Executors.newFixedThreadPool(virtualUsers);
        List<Future<?>> futures = new ArrayList<>();
        for (int userIndex = 0; userIndex < virtualUsers; userIndex++) {
            int index = userIndex;
            futures.add(pool.submit(() -> {
                Supplier<Boolean> scenario = scenarioFactory.apply(index);
                while (System.nanoTime() < endAtNanos) {
                    long startNanos = System.nanoTime();
                    boolean ok;
                    try {
                        ok = Boolean.TRUE.equals(scenario.get());
                    } catch (RuntimeException e) {
                        ok = false;
                    }
                    latenciesMs.add((System.nanoTime() - startNanos) / 1_000_000);
                    (ok ? successCount : failureCount).incrementAndGet();
                }
            }));
        }
        awaitAll(futures);
        pool.shutdown();

        return summarize(latenciesMs, successCount.get(), failureCount.get(), duration, thresholdP95Ms, thresholdErrorRatePct);
    }

    private static void awaitAll(List<Future<?>> futures) {
        RuntimeException firstFailure = null;
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception e) {
                if (firstFailure == null) {
                    firstFailure = new RuntimeException("virtual user thread failed", e);
                }
            }
        }
        if (firstFailure != null) {
            throw firstFailure;
        }
    }

    private static LoadTestResult summarize(ConcurrentLinkedQueue<Long> latenciesMsQueue, int successCount,
                                             int failureCount, Duration duration,
                                             double thresholdP95Ms, double thresholdErrorRatePct) {
        List<Long> sorted = new ArrayList<>(latenciesMsQueue);
        Collections.sort(sorted);
        int total = successCount + failureCount;

        double errorRatePercent = total == 0 ? 0.0 : (failureCount * 100.0) / total;
        double throughputPerSecond = total / Math.max(duration.toMillis() / 1000.0, 0.001);
        double min = sorted.isEmpty() ? 0 : sorted.get(0);
        double max = sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1);
        double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0);
        double p50 = percentile(sorted, 50);
        double p90 = percentile(sorted, 90);
        double p95 = percentile(sorted, 95);
        double p99 = percentile(sorted, 99);

        List<String> failureReasons = new ArrayList<>();
        if (p95 > thresholdP95Ms) {
            failureReasons.add(String.format("p95 latency %.1fms exceeded threshold %.1fms", p95, thresholdP95Ms));
        }
        if (errorRatePercent > thresholdErrorRatePct) {
            failureReasons.add(String.format("error rate %.2f%% exceeded threshold %.2f%%", errorRatePercent, thresholdErrorRatePct));
        }

        return new LoadTestResult(total, successCount, failureCount, errorRatePercent, throughputPerSecond,
                min, max, avg, p50, p90, p95, p99, failureReasons.isEmpty(), failureReasons);
    }

    private static double percentile(List<Long> sortedAscending, double percentile) {
        if (sortedAscending.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(percentile / 100.0 * sortedAscending.size()) - 1;
        index = Math.max(0, Math.min(sortedAscending.size() - 1, index));
        return sortedAscending.get(index);
    }
}
