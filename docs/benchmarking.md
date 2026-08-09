# Dataset Generation and Query Benchmarking

Phase 8 provides a deterministic large-data workload and a repeatable comparison between the raw analytics query and the indexed aggregate path.

## Dataset shape

The default generator creates:

- 10,000 synthetic securities with stable UUIDs and symbols.
- 1,000,000 processed transactions in one benchmark portfolio.
- Thirteen monthly prices per security, covering the valuation period without adding millions of unnecessary daily ticks.
- Current positions and a reconciled cash balance derived from the generated transactions.

The benchmark portfolio ID is `33333333-3333-3333-3333-333333333333`. Generated transaction IDs and security IDs are deterministic, so an interrupted run can be repeated without duplicating rows.

## Run a small validation dataset

Start the Compose stack, then exercise the scripts with a small dataset before the full run:

```bash
docker compose up -d
SECURITY_COUNT=100 TRANSACTION_COUNT=1000 PRICE_MONTHS=3 \
  ./scripts/generate-benchmark-data.sh
```

## Generate the résumé-scale dataset

```bash
SECURITY_COUNT=10000 TRANSACTION_COUNT=1000000 PRICE_MONTHS=13 \
  ./scripts/generate-benchmark-data.sh
```

The script prints PostgreSQL timings and final row counts. Existing deterministic rows are reused, and aggregates for the benchmark portfolio are cleared so they cannot become stale.

## Benchmark the query paths

```bash
RAW_BENCHMARK_RUNS=3 AGGREGATE_BENCHMARK_RUNS=50 \
  ./scripts/run-query-benchmark.sh
```

The harness first materializes the same 30-day result returned by the raw valuation query. It then measures raw and indexed-aggregate checksums using PostgreSQL's monotonic wall-clock timestamps. The larger aggregate sample count reduces timer noise for the much faster query.

Each execution writes a timestamped text artifact under `benchmarks/reports/` containing:

- UTC timestamp and host/kernel details.
- Docker client and server versions.
- Dataset row counts.
- Run counts, mean, median, and p95 latency for both paths.
- The measured mean-latency improvement percentage.

Do not replace the measured percentage with the résumé's target range. If the result differs from 38–42%, preserve the result and revise the résumé claim or run a separately documented end-to-end API benchmark that measures the intended workload.

## Cleanup

The dataset intentionally persists in the normal PostgreSQL volume. The broad reset command `docker compose down -v` deletes all local platform data, not only benchmark rows. Use it only when a complete reset is intended.

