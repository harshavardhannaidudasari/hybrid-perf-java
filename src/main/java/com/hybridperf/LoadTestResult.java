package com.hybridperf;

import java.util.List;

/** Summary stats + pass/fail verdict for one {@link LoadTestRunner#run} call. */
public class LoadTestResult {

    public final int totalIterations;
    public final int successCount;
    public final int failureCount;
    public final double errorRatePercent;
    public final double throughputPerSecond;
    public final double minMs;
    public final double maxMs;
    public final double avgMs;
    public final double p50Ms;
    public final double p90Ms;
    public final double p95Ms;
    public final double p99Ms;
    public final boolean passed;
    public final List<String> failureReasons;

    public LoadTestResult(int totalIterations, int successCount, int failureCount,
                           double errorRatePercent, double throughputPerSecond,
                           double minMs, double maxMs, double avgMs,
                           double p50Ms, double p90Ms, double p95Ms, double p99Ms,
                           boolean passed, List<String> failureReasons) {
        this.totalIterations = totalIterations;
        this.successCount = successCount;
        this.failureCount = failureCount;
        this.errorRatePercent = errorRatePercent;
        this.throughputPerSecond = throughputPerSecond;
        this.minMs = minMs;
        this.maxMs = maxMs;
        this.avgMs = avgMs;
        this.p50Ms = p50Ms;
        this.p90Ms = p90Ms;
        this.p95Ms = p95Ms;
        this.p99Ms = p99Ms;
        this.passed = passed;
        this.failureReasons = failureReasons;
    }

    public String summary() {
        return String.format(
                "iterations=%d success=%d failure=%d errorRate=%.2f%% throughput=%.2f/s "
                        + "min=%.1fms avg=%.1fms p50=%.1fms p90=%.1fms p95=%.1fms p99=%.1fms max=%.1fms passed=%s%s",
                totalIterations, successCount, failureCount, errorRatePercent, throughputPerSecond,
                minMs, avgMs, p50Ms, p90Ms, p95Ms, p99Ms, maxMs, passed,
                failureReasons.isEmpty() ? "" : " reasons=" + failureReasons);
    }
}
