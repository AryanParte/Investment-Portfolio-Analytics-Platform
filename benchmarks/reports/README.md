# Recorded Query Benchmark

The canonical Phase 8 run is `query-benchmark-20260809T163715Z.txt`.

Dataset:

- 10,000 generated securities.
- 1,000,000 processed transactions touching all 10,000 securities.
- 130,000 market-price observations.
- Transaction dates from 2025-01-01 through 2025-12-31.
- Thirty materialized daily portfolio values for the measured window.

Measured on the recorded Apple Silicon macOS host using Docker 29.6.2 and PostgreSQL 16:

| Query path | Runs | Mean | Median | p95 |
| --- | ---: | ---: | ---: | ---: |
| Raw reconstruction | 3 | 26,813.207 ms | 26,743.600 ms | 27,749.094 ms |
| Indexed aggregate | 50 | 0.024 ms | 0.005 ms | 0.015 ms |

Based on the recorded means, the indexed lookup was approximately 99.99991% faster for this intentionally extreme database-only workload. The raw report rounds this to 100.00%; later harness runs retain six decimal places.

This result does not validate the résumé's narrower 38–42% claim. Phase 9 should either revise that bullet to accurately describe this benchmark or measure a separately defined end-to-end workload whose result supports a different claim.

## Recorded load test

The canonical load run is `load-test-20260809T183919Z.json`: 700 requests at concurrency 700, 700 HTTP 200 responses, 572.905 requests/second, and 1,173.890 ms p95 latency. See `docs/load-testing.md` for interpretation and environment details.
