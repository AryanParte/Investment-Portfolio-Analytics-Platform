# Résumé Claims and Evidence

## Recommended final bullets

**Investment Portfolio Analytics Platform** — Charlotte, NC  
*Java, Spring Boot, Python, Kafka, PostgreSQL, Docker, Kubernetes, React* — Aug 2025–Nov 2025

- Built Java/Spring Boot microservices and Kafka event pipelines for real-time portfolio and synthetic market-data processing; generated and analyzed 1,000,000 transactions spanning 10,000 securities.
- Developed Python/FastAPI analytics for volatility, Sharpe ratio, and maximum drawdown, using indexed materialized valuations to reduce mean 30-day database-query latency from 26.8 seconds to 0.024 milliseconds on the million-transaction dataset.
- Containerized the platform with Docker and authored Kubernetes probes, resource controls, and horizontal autoscaling; completed 700 concurrent local analytics requests with 100% request success and 1.174-second p95 latency.

## Evidence map

| Claim | Evidence | Boundary |
| --- | --- | --- |
| Java/Spring Boot microservices | Transaction and market-data source, Docker images, six Java tests | The million rows were generated directly in PostgreSQL; do not say all million traversed Kafka. |
| Kafka pipelines | Versioned schemas, publishers, six-partition topics, observed offsets | This is an MVP post-commit publisher, not a transactional outbox. |
| 1M transactions / 10K securities | Generator output and database integrity queries | Entirely synthetic local data. |
| Financial analytics | Python calculations and ten tests | Does not model dividends, splits, fees, or taxes. |
| Query optimization | Timestamped raw report and benchmark summary | Database-only synthetic workload; result is much larger than the original 38–42% claim. |
| Docker/Kubernetes | Healthy Compose stack and 20 rendered Kubernetes resources | Kubernetes manifests were structurally validated but not applied to a live cluster. |
| 700 concurrency | Timestamped JSON load report | One local test; not a long-term availability measurement. |

## Claims that should not be used

- “Maintained 99.9% availability.” The project has no long-duration availability study.
- “Processed 1M events through Kafka.” The verified million rows were inserted by the deterministic bulk generator.
- “Deployed Kubernetes autoscaling.” HPAs were authored and validated, but no live cluster execution was recorded.
- “Improved performance by 38–42%.” The recorded database-only comparison measured approximately 99.99991%; use the actual latency values and workload definition.

