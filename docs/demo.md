# Five-Minute Demonstration

## Start and verify

```bash
docker compose up -d --build
docker compose ps
./scripts/smoke-test.sh
```

Open the dashboard at `http://localhost:3000` and Kafka UI at `http://localhost:8085`. If those ports are occupied, copy `.env.example` to `.env` and change the published ports.

## Talking points

1. Show the dashboard's portfolio value, holdings, risk metrics, and recent activity.
2. Submit or describe a buy transaction and explain atomic cash/position accounting in the transaction service.
3. Show `portfolio.transactions.v1` and `market.prices.v1` in Kafka UI.
4. Explain raw reconstruction versus indexed daily valuations in the analytics service.
5. Open the preserved benchmark and load-test reports rather than quoting unrecorded numbers.
6. Show the Kubernetes Deployments, StatefulSets, probes, resource controls, and HPAs as local deployment packaging.

## Honest MVP limitations

- Synthetic prices and trades only.
- Post-commit Kafka publishing can lose an event after a database commit; a transactional outbox is the production follow-up.
- Single-node PostgreSQL and Kafka are demonstration infrastructure.
- Kubernetes manifests were rendered and structurally validated, not deployed to a live cluster.
- Local benchmark results should not be generalized to production capacity or uptime.

