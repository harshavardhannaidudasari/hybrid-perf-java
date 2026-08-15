package com.hybridperf.tests;

import com.hybridperf.HttpScenarios;
import com.hybridperf.LoadTestResult;
import com.hybridperf.LoadTestRunner;
import com.hybridperf.PerfConfig;
import org.testng.annotations.Test;

import java.time.Duration;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/** Runs real concurrent HTTP load against the live target - no mocking, real network calls. */
public class HttpLoadTest {

    @Test
    public void loadTestAgainstLiveTargetMeetsDefaultThresholds() {
        String url = PerfConfig.HTTP_TARGET_URL + PerfConfig.HTTP_TARGET_PATH;

        LoadTestResult result = LoadTestRunner.run(5, Duration.ofSeconds(3), HttpScenarios.get(url));

        assertTrue(result.passed, "expected default thresholds to pass against a healthy live target: " + result.summary());
        assertTrue(result.totalIterations > 0, "expected at least one iteration to have run");
        assertTrue(result.throughputPerSecond > 0, "expected positive throughput");
    }

    @Test
    public void loadTestFailsWhenThresholdIsUnrealistic() {
        String url = PerfConfig.HTTP_TARGET_URL + PerfConfig.HTTP_TARGET_PATH;

        // A 1ms p95 threshold against a real network call is intentionally impossible -
        // proves the threshold-fail path genuinely triggers, not just the happy path.
        LoadTestResult result = LoadTestRunner.run(2, Duration.ofSeconds(2), 1.0, 5.0, HttpScenarios.get(url));

        assertFalse(result.passed, "expected an unrealistic 1ms p95 threshold to fail: " + result.summary());
        assertTrue(result.failureReasons.stream().anyMatch(reason -> reason.contains("p95")));
    }
}
