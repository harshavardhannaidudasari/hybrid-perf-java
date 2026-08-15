package com.hybridperf.tests;

import com.hybridperf.DbClient;
import com.hybridperf.DbScenarios;
import com.hybridperf.LoadTestResult;
import com.hybridperf.LoadTestRunner;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.time.Duration;

import static org.testng.Assert.assertTrue;

/**
 * Runs real concurrent DB load against whichever engine PerfConfig.DB_ENGINE
 * points at - sqlite by default (no server needed), or postgres/mysql when
 * CI sets HYBRID_DB_ENGINE and spins up the matching service container, same
 * pattern as hybrid-db-java's RelationalCrudTest.
 */
public class DbLoadTest {

    private DbClient setupClient;

    @BeforeClass
    public void setUp() {
        setupClient = new DbClient();
        setupClient.execute("DROP TABLE IF EXISTS users");
        setupClient.execute(DbClient.createUsersTableSql());
    }

    @AfterClass
    public void tearDown() {
        setupClient.execute("DROP TABLE IF EXISTS users");
        setupClient.close();
    }

    @Test
    public void loadTestAgainstConfiguredEngineMeetsDefaultThresholds() {
        LoadTestResult result = LoadTestRunner.run(5, Duration.ofSeconds(3), DbScenarios.insertAndSelect());

        assertTrue(result.passed, "expected default thresholds to pass against the configured DB engine: " + result.summary());
        assertTrue(result.totalIterations > 0, "expected at least one iteration to have run");
        assertTrue(result.throughputPerSecond > 0, "expected positive throughput");
    }
}
