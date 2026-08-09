#!/bin/sh
set -eu

portfolio_id="11111111-1111-1111-1111-111111111111"
security_id="22222222-2222-2222-2222-222222222221"
transaction_api="${TRANSACTION_API_URL:-http://localhost:8081}"
market_api="${MARKET_API_URL:-http://localhost:8082}"
analytics_api="${ANALYTICS_API_URL:-http://localhost:8083}"
today="$(date -u +%Y-%m-%d)"

wait_for() {
  name="$1"
  url="$2"
  attempts=0
  until curl -fsS "$url" >/dev/null 2>&1; do
    attempts=$((attempts + 1))
    if [ "$attempts" -ge 30 ]; then
      echo "$name did not become ready" >&2
      exit 1
    fi
    sleep 2
  done
}

wait_for "transaction service" "$transaction_api/actuator/health/readiness"
wait_for "market-data service" "$market_api/actuator/health/readiness"
wait_for "analytics service" "$analytics_api/health/live"

curl -fsS -X POST "$market_api/api/v1/market-prices" \
  -H 'Content-Type: application/json' \
  -d "{\"securityId\":\"$security_id\",\"price\":125.50,\"source\":\"SMOKE_TEST\"}" >/dev/null

transaction_count="$(curl -fsS "$transaction_api/api/v1/portfolios/$portfolio_id/transactions?limit=1" \
  | python3 -c 'import json,sys; print(len(json.load(sys.stdin)))')"

if [ "$transaction_count" -eq 0 ]; then
  curl -fsS -X POST "$transaction_api/api/v1/portfolios/$portfolio_id/transactions" \
    -H 'Content-Type: application/json' \
    -d "{\"securityId\":\"$security_id\",\"side\":\"BUY\",\"quantity\":100,\"price\":125.50}" >/dev/null
fi

curl -fsS -X POST \
  "$analytics_api/api/v1/analytics/portfolios/$portfolio_id/refresh?start_date=$today&end_date=$today" >/dev/null

curl -fsS \
  "$analytics_api/api/v1/analytics/portfolios/$portfolio_id?start_date=$today&end_date=$today&source=aggregated" \
  | python3 -c 'import json,sys; payload=json.load(sys.stdin); assert payload["metrics"]["observation_count"] >= 1; print("Smoke test passed: analytics and event-backed portfolio flow are reachable.")'

