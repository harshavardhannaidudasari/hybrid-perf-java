# Hybrid Performance Testing Framework (Java)

[![CI](https://github.com/harshavardhannaidudasari/hybrid-perf-java/actions/workflows/ci.yml/badge.svg)](https://github.com/harshavardhannaidudasari/hybrid-perf-java/actions/workflows/ci.yml)

A small, reusable concurrent load-testing engine built to be **imported by
other projects**, not just run standalone - the performance-layer sibling to
this account's `hybrid-web-mobile-*`, `hybrid-selfheal-*`, `hybrid-api-*`,
and `hybrid-db-*` project families.

## Why this exists

Functional tests (the other 4 families) prove a system behaves correctly
for one request at a time. This proves it still behaves correctly - and
fast enough - under concurrent load. `LoadTestRunner` is meant to be added
as a dependency wherever that question matters, pointed at any "one
iteration" scenario (an HTTP call, a DB query, anything reducible to
"succeeded or didn't, took this long").

**"Universal"** here means: `LoadTestRunner` itself has no idea what a
scenario *does* - it just drives whatever `Supplier<Boolean>` it's given
with N concurrent virtual users for a fixed duration, and reports
throughput/latency/pass-fail. This repo ships two ready-made scenarios to
prove that genuinely works against two very different kinds of target:

1. **HTTP** (`HttpScenarios`) - GETs the configured URL (defaults to
   [dummyjson.com](https://dummyjson.com), the same target `hybrid-api-java`
   verified live).
2. **Database** (`DbScenarios`, `DbClient`) - inserts + selects a row, on
   whichever relational engine `HYBRID_DB_ENGINE` points at (sqlite by
   default, postgres/mysql in CI) - same swap story as `hybrid-db-java`.

## Using this as a library

```java
// Any scenario reducible to "did it succeed" works - here, HTTP:
LoadTestResult result = LoadTestRunner.run(
        10,                              // virtual users
        Duration.ofSeconds(5),           // duration
        HttpScenarios.get("https://dummyjson.com/products/1"));

System.out.println(result.summary());
// iterations=428 success=428 failure=0 errorRate=0.00% throughput=85.60/s
// min=42.0ms avg=57.3ms p50=55.0ms p90=68.0ms p95=74.0ms p99=91.0ms max=112.0ms passed=true

if (!result.passed) {
    throw new AssertionError("performance regression: " + result.failureReasons);
}
```

## What's in the box

| File | Purpose |
|---|---|
| `LoadTestRunner` | Drives a scenario with N concurrent virtual users for a fixed duration, computes throughput/latency percentiles, applies pass/fail thresholds |
| `LoadTestResult` | Iteration counts, error rate, throughput, min/avg/p50/p90/p95/p99/max latency (ms), `passed`, `failureReasons` |
| `HttpScenarios` | Ready-made HTTP GET scenario (one shared, thread-safe `HttpClient`) |
| `DbScenarios` / `DbClient` | Ready-made DB insert+select scenario (one JDBC connection per virtual user - connections aren't thread-safe) |
| `PerfConfig` | Every setting + its env var override, in one place |

`scenarioFactory` is called once **per virtual user**, not once per
iteration - so each virtual user can own resources that must not be shared
across threads (a DB connection, for instance), while something genuinely
shareable (an `HttpClient`) can be built once outside the factory and
captured by every virtual user's closure.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `HYBRID_API_BASE_URL` | `https://dummyjson.com` | HTTP scenario target (same variable name as `hybrid-api-*`) |
| `HYBRID_PERF_HTTP_PATH` | `/products/1` | Path appended to the target for the HTTP scenario |
| `HYBRID_DB_ENGINE` / `HYBRID_DB_HOST` / `HYBRID_DB_PORT` / `HYBRID_DB_NAME` / `HYBRID_DB_USER` / `HYBRID_DB_PASSWORD` / `HYBRID_DB_SQLITE_PATH` | see `hybrid-db-java` | DB scenario target (identical variable names) |
| `HYBRID_PERF_VIRTUAL_USERS` | `10` | Concurrent virtual users |
| `HYBRID_PERF_DURATION_SECONDS` | `5` | How long to run |
| `HYBRID_PERF_THRESHOLD_P95_MS` | `2000` | Fail if p95 latency exceeds this |
| `HYBRID_PERF_THRESHOLD_ERROR_RATE_PCT` | `5` | Fail if error rate exceeds this |

## Setup

```bash
cd hybrid-perf-java
mvn -DskipTests compile
```

## Running

```bash
mvn test
```

Runs real concurrent load against the live `dummyjson.com` API and a real
sqlite file - no mocking. `LoadTestRunner.run` also has an overload taking
explicit thresholds (`run(users, duration, thresholdP95Ms, thresholdErrorRatePct, scenarioFactory)`)
used by the test suite to prove the fail path genuinely works, not just the
happy path.

## What's actually been verified (last real run)

`mvn test` -> **3/3 passed**:

| Test | What it proves |
|---|---|
| `loadTestAgainstLiveTargetMeetsDefaultThresholds` | Real concurrent HTTP load (5 virtual users, 3s) against dummyjson.com passes default thresholds with positive throughput |
| `loadTestFailsWhenThresholdIsUnrealistic` | An intentionally impossible 1ms p95 threshold against a real network call correctly fails, with a `failureReasons` entry naming p95 - proves the runner doesn't just report metrics, it genuinely judges them |
| `loadTestAgainstConfiguredEngineMeetsDefaultThresholds` | Real concurrent DB load (5 virtual users, 3s, insert+select) against the configured engine passes default thresholds |

CI additionally runs the whole suite against **postgres 16** and **mysql 8**
service containers (`HYBRID_DB_ENGINE` swapped per step), same pattern as
`hybrid-db-java` - proving the DB scenario's "any engine" claim against real
servers, not just sqlite.

## Bug found by actually running this

A Javadoc comment containing the literal string `hybrid-api-*/hybrid-db-*`
broke compilation - `*/` inside a `/** ... */` block closes the comment
early, so everything after it was parsed as code, not documentation.
`mvn compile` caught this immediately (a real compiler error, not a subtle
runtime issue), fixed by adding a space: `hybrid-api-* and hybrid-db-*`.

## CI

`.github/workflows/ci.yml` on `master` runs the suite against sqlite, then
against real Postgres and MySQL service containers - three full runs in one
job.
