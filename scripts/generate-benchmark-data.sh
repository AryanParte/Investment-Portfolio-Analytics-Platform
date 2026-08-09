#!/bin/sh
set -eu

security_count="${SECURITY_COUNT:-10000}"
transaction_count="${TRANSACTION_COUNT:-1000000}"
price_months="${PRICE_MONTHS:-13}"

case "$security_count:$transaction_count:$price_months" in
  *[!0-9:]*|:*|*::*) echo "benchmark sizes must be positive integers" >&2; exit 2 ;;
esac
if [ "$security_count" -eq 0 ] || [ "$transaction_count" -eq 0 ] || [ "$price_months" -eq 0 ]; then
  echo "benchmark sizes must be positive integers" >&2
  exit 2
fi

project_root="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"

docker compose -f "$project_root/docker-compose.yml" exec -T postgres \
  psql -v ON_ERROR_STOP=1 \
       -v security_count="$security_count" \
       -v transaction_count="$transaction_count" \
       -v price_months="$price_months" \
       -U "${POSTGRES_USER:-portfolio}" \
       -d "${POSTGRES_DB:-portfolio}" \
  < "$project_root/benchmarks/sql/generate_dataset.sql"
