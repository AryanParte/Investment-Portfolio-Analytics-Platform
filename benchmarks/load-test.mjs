import { writeFile } from "node:fs/promises";
import os from "node:os";
import process from "node:process";
import { performance } from "node:perf_hooks";

const benchmarkPortfolio = "33333333-3333-3333-3333-333333333333";
const defaultUrl = `http://localhost:8083/api/v1/analytics/portfolios/${benchmarkPortfolio}?start_date=2025-12-01&end_date=2025-12-30&source=aggregated`;

function positiveInteger(name, fallback) {
  const value = Number.parseInt(process.env[name] ?? String(fallback), 10);
  if (!Number.isInteger(value) || value < 1) {
    throw new Error(`${name} must be a positive integer`);
  }
  return value;
}

function percentile(sortedValues, percentileValue) {
  if (sortedValues.length === 0) return null;
  const rank = Math.max(0, Math.ceil(percentileValue * sortedValues.length) - 1);
  return Number(sortedValues[rank].toFixed(3));
}

const requestCount = positiveInteger("LOAD_REQUESTS", 700);
const requestedConcurrency = positiveInteger("LOAD_CONCURRENCY", 700);
const concurrency = Math.min(requestedConcurrency, requestCount);
const timeoutMs = positiveInteger("LOAD_TIMEOUT_MS", 30000);
const warmupRequests = positiveInteger("LOAD_WARMUP_REQUESTS", 10);
const minimumSuccessPercent = Number.parseFloat(process.env.LOAD_MINIMUM_SUCCESS_PERCENT ?? "99.9");
const targetUrl = process.env.LOAD_TARGET_URL ?? defaultUrl;
const reportPath = process.argv[2];

if (!reportPath) throw new Error("usage: node benchmarks/load-test.mjs REPORT_PATH");
if (!Number.isFinite(minimumSuccessPercent) || minimumSuccessPercent < 0 || minimumSuccessPercent > 100) {
  throw new Error("LOAD_MINIMUM_SUCCESS_PERCENT must be between 0 and 100");
}

async function executeRequest() {
  const startedAt = performance.now();
  try {
    const response = await fetch(targetUrl, {
      headers: { accept: "application/json" },
      signal: AbortSignal.timeout(timeoutMs),
    });
    await response.arrayBuffer();
    return {
      ok: response.ok,
      status: response.status,
      elapsedMs: performance.now() - startedAt,
      error: response.ok ? null : `HTTP ${response.status}`,
    };
  } catch (error) {
    return {
      ok: false,
      status: 0,
      elapsedMs: performance.now() - startedAt,
      error: error instanceof Error ? error.message : String(error),
    };
  }
}

for (let index = 0; index < warmupRequests; index += 1) {
  const warmup = await executeRequest();
  if (!warmup.ok) throw new Error(`warmup request failed: ${warmup.error}`);
}

const results = new Array(requestCount);
let releaseWorkers;
const startBarrier = new Promise((resolve) => {
  releaseWorkers = resolve;
});

const workers = Array.from({ length: concurrency }, (_, workerIndex) => (async () => {
  await startBarrier;
  for (let requestIndex = workerIndex; requestIndex < requestCount; requestIndex += concurrency) {
    results[requestIndex] = await executeRequest();
  }
})());

const wallStartedAt = performance.now();
releaseWorkers();
await Promise.all(workers);
const durationMs = performance.now() - wallStartedAt;

const successful = results.filter((result) => result.ok);
const failed = results.filter((result) => !result.ok);
const latencies = results.map((result) => result.elapsedMs).sort((left, right) => left - right);
const statusCounts = Object.fromEntries(
  [...new Set(results.map((result) => result.status))]
    .sort((left, right) => left - right)
    .map((status) => [String(status), results.filter((result) => result.status === status).length]),
);
const errorCounts = Object.fromEntries(
  [...new Set(failed.map((result) => result.error ?? "unknown"))]
    .sort()
    .map((error) => [error, failed.filter((result) => (result.error ?? "unknown") === error).length]),
);
const successPercent = (successful.length / requestCount) * 100;

const report = {
  generated_at_utc: new Date().toISOString(),
  target_url: targetUrl,
  workload: {
    requests: requestCount,
    concurrency,
    warmup_requests: warmupRequests,
    timeout_ms: timeoutMs,
  },
  results: {
    successful_requests: successful.length,
    failed_requests: failed.length,
    success_percent: Number(successPercent.toFixed(6)),
    duration_ms: Number(durationMs.toFixed(3)),
    throughput_requests_per_second: Number(((requestCount / durationMs) * 1000).toFixed(3)),
    latency_ms: {
      min: percentile(latencies, 0),
      p50: percentile(latencies, 0.5),
      p95: percentile(latencies, 0.95),
      p99: percentile(latencies, 0.99),
      max: percentile(latencies, 1),
    },
    status_counts: statusCounts,
    error_counts: errorCounts,
  },
  environment: {
    hostname: os.hostname(),
    platform: os.platform(),
    release: os.release(),
    architecture: os.arch(),
    cpu_model: os.cpus()[0]?.model ?? "unknown",
    logical_cpu_count: os.cpus().length,
    total_memory_bytes: os.totalmem(),
    node_version: process.version,
  },
  threshold: {
    minimum_success_percent: minimumSuccessPercent,
    passed: successPercent >= minimumSuccessPercent,
  },
};

await writeFile(reportPath, `${JSON.stringify(report, null, 2)}\n`, "utf8");
process.stdout.write(`${JSON.stringify(report, null, 2)}\n`);

if (!report.threshold.passed) process.exitCode = 1;

