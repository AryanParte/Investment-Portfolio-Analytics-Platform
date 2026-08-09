#!/bin/sh
set -eu

raw_runs="${RAW_BENCHMARK_RUNS:-3}"
aggregate_runs="${AGGREGATE_BENCHMARK_RUNS:-50}"
project_root="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
report_dir="$project_root/benchmarks/reports"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
report="$report_dir/query-benchmark-$timestamp.txt"

mkdir -p "$report_dir"
{
  echo "timestamp_utc=$timestamp"
  echo "raw_runs=$raw_runs"
  echo "aggregate_runs=$aggregate_runs"
  uname -a | sed 's/^/host=/'
  docker version --format 'docker_client={{.Client.Version}} docker_server={{.Server.Version}}'
} > "$report"

docker compose -f "$project_root/docker-compose.yml" exec -T postgres \
  psql -v ON_ERROR_STOP=1 \
       -v raw_runs="$raw_runs" \
       -v aggregate_runs="$aggregate_runs" \
       -U "${POSTGRES_USER:-portfolio}" \
       -d "${POSTGRES_DB:-portfolio}" \
  < "$project_root/benchmarks/sql/benchmark_queries.sql" >> "$report"

cat "$report"

echo "Benchmark report saved to $report"
