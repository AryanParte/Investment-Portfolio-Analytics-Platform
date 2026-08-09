#!/bin/sh
set -eu

project_root="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
timestamp="$(date -u +%Y%m%dT%H%M%SZ)"
report="$project_root/benchmarks/reports/load-test-$timestamp.json"

node "$project_root/benchmarks/load-test.mjs" "$report"
echo "Load-test report saved to $report"

