# Architecture

## Goal

Build a locally deployable portfolio-processing platform that demonstrates Java microservices, event-driven processing, Python financial analytics, container orchestration, and measurable load behavior using entirely simulated data.

## Service boundaries

| Component | Responsibility | Primary technology |
| --- | --- | --- |
| Transaction service | Portfolio lifecycle, trade validation, positions, transaction events | Java / Spring Boot |
| Market-data service | Simulated prices, price history, price events | Java / Spring Boot |
| Analytics service | Returns, volatility, Sharpe ratio, drawdown, exposure | Python / FastAPI |
| Dashboard | Portfolio and service-health views | React / TypeScript |
| PostgreSQL | Durable transactional and analytical data | PostgreSQL 16 |
| Kafka | Transaction and price event transport | Apache Kafka |

```mermaid
flowchart LR
    UI["React dashboard"] --> TX["Transaction service"]
    UI --> MD["Market-data service"]
    UI --> AN["Analytics service"]
    TX --> DB[("PostgreSQL")]
    MD --> DB
    AN --> DB
    TX --> K{{"Kafka"}}
    MD --> K
```

## Kafka topics

- `portfolio.transactions.v1`: submitted and terminal transaction events.
- `market.prices.v1`: simulated security-price updates.
- `portfolio.analytics.refresh.v1`: requests to recompute materialized analytics.
- `portfolio.dead-letter.v1`: events rejected after bounded retries.

Topics are versioned because event schemas must evolve independently of deployments. Event IDs allow consumers to implement idempotency.

## Data consistency

The transaction service owns portfolio cash, positions, and transaction state. Database writes remain strongly consistent inside a service transaction. Kafka delivery is at least once, so consumers must tolerate duplicates. The MVP initially publishes after persistence; an outbox table is a documented reliability upgrade if dual-write loss becomes relevant during testing.

Market prices and analytical projections are eventually consistent. The dashboard should display data timestamps rather than implying that every panel represents one atomic snapshot.

## Analytics strategy

The baseline path calculates portfolio history from raw transactions and prices. The optimized path reads `portfolio_daily_values`, indexed by portfolio and date. Benchmarking these named paths produces an explainable performance comparison rather than an invented percentage.

## Local and Kubernetes operation

Docker Compose is the canonical local demonstration environment. Kubernetes manifests mirror service configuration and add readiness/liveness probes, resource requests, persistent infrastructure, and horizontal pod autoscaling. No cloud account is required.

## Scale claims

The generator has produced 10,000 synthetic securities and 1,000,000 synthetic transactions. Load tests report request count, concurrency, latency percentiles, error rate, and machine/test conditions. A local load-test success rate is not presented as long-term production availability.

The market-data simulator remains single-replica in Kubernetes because scaling an in-process scheduler without leader election would duplicate ticks. Transaction, analytics, and dashboard workloads have CPU-based HPAs.

