# Investment Portfolio Analytics Platform

A local-first distributed portfolio-processing and financial-analytics platform built with Java, Spring Boot, Python, Kafka, PostgreSQL, React, Docker, and Kubernetes.

> Status: MVP complete. The full local stack, million-transaction dataset, query benchmark, 700-concurrency load test, Docker runtime, and Kubernetes packaging have all been implemented and documented.

## System flow

1. A generator submits simulated buy and sell transactions.
2. Spring Boot services persist portfolio state and exchange Kafka events.
3. A Python service computes performance and risk analytics.
4. A React dashboard presents holdings, performance, risk, and recent activity.
5. Reproducible scripts generate scale data and preserve query/load-test evidence.

All portfolios, securities, transactions, and market prices are synthetic.

## Local quick start

Requirements: Docker with Compose v2 and GNU Make (optional).

```bash
cp .env.example .env
docker compose up -d --build
docker compose ps
./scripts/smoke-test.sh
```

The dashboard is available at <http://localhost:3000> and Kafka UI at <http://localhost:8085>. PostgreSQL listens on `5432`, Kafka on `9092`, and the three APIs on `8081`–`8083` by default. All host ports are configurable in `.env`; see the [container runbook](docs/local-containers.md).

Stop the infrastructure with:

```bash
docker compose down
```

Use `docker compose down -v` only when intentionally resetting the local database.

## Documentation

- [Architecture](docs/architecture.md)
- [API examples](docs/api.md)
- [Local container runbook](docs/local-containers.md)
- [Local Kubernetes runbook](docs/kubernetes.md)
- [Dataset generation and query benchmarking](docs/benchmarking.md)
- [Load testing](docs/load-testing.md)
- [Résumé claims and evidence](docs/resume-evidence.md)
- [Demonstration guide](docs/demo.md)
- [Phase ledger](docs/phase-ledger.md)
- [Transaction event contract](contracts/transaction-event.schema.json)
- [Market-price event contract](contracts/market-price-event.schema.json)

## Measured local results

- Generated exactly 10,000 securities, 1,000,000 processed transactions, and 130,000 market prices.
- Raw 30-day valuation reconstruction: 26,813.207 ms mean over three database runs.
- Indexed aggregate lookup: 0.024 ms mean over 50 database runs.
- Load test: 700/700 successful responses at concurrency 700, 572.905 requests/second, and 1,173.890 ms p95 latency.

These are local synthetic-workload results on an Apple M3 with 16 GB memory. They are reproducible benchmark evidence, not production uptime or cloud-scale claims.

## Implemented services

- [Transaction service](services/transaction-service/README.md): portfolio and security creation, trade processing, cash/position accounting, rejection behavior, REST endpoints, and Kafka event publication.
- [Market-data service](services/market-data-service/README.md): manual and simulated price ticks, price history, paged random-walk generation, and Kafka price events.
- [Analytics service](services/analytics-service/README.md): raw and pre-aggregated portfolio valuation, returns, volatility, Sharpe ratio, maximum drawdown, and aggregate refresh APIs.
- [React dashboard](frontend/README.md): performance, risk, holdings, transaction activity, typed service integration, and an explicit simulated-data fallback.
