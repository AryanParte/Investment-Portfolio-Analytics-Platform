# Load Testing

The Phase 9 harness targets the indexed 30-day analytics response for the million-transaction benchmark portfolio.

## Run

```bash
./scripts/run-load-test.sh
```

Defaults:

- 700 total requests.
- 700 concurrent workers released together.
- Ten warmup requests excluded from measurements.
- Thirty-second per-request timeout.
- 99.9% minimum request-success threshold.

Override these with `LOAD_REQUESTS`, `LOAD_CONCURRENCY`, `LOAD_WARMUP_REQUESTS`, `LOAD_TIMEOUT_MS`, `LOAD_MINIMUM_SUCCESS_PERCENT`, or `LOAD_TARGET_URL`.

## Canonical result

The evidence run is saved as `benchmarks/reports/load-test-20260809T183919Z.json`.

| Measurement | Result |
| --- | ---: |
| Requests | 700 |
| Concurrency | 700 |
| Successful responses | 700 |
| Failed responses | 0 |
| Request success | 100% |
| Duration | 1,221.842 ms |
| Throughput | 572.905 requests/second |
| p50 latency | 944.111 ms |
| p95 latency | 1,173.890 ms |
| p99 latency | 1,176.712 ms |
| Maximum latency | 1,177.800 ms |

Environment: Apple M3, eight logical CPUs, 16 GB memory, macOS arm64, Node.js 23.7.0, and local Docker containers.

## Interpretation

This run supports the statement that the service completed 700 simultaneous local analytics requests with 100% request success. It does not establish 99.9% long-term availability: availability requires a defined observation window, repeated sampling, and failure/maintenance accounting.

