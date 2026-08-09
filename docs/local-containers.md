# Local Container Runbook

## Start the complete platform

```bash
cp .env.example .env
docker compose up -d --build
docker compose ps
./scripts/smoke-test.sh
```

The first build downloads Java, Node, Python, Kafka, and PostgreSQL layers. Later builds reuse Docker's cache.

Default endpoints:

| Component | URL or port |
| --- | --- |
| Dashboard | http://localhost:3000 |
| Transaction API | http://localhost:8081 |
| Market-data API | http://localhost:8082 |
| Analytics API/docs | http://localhost:8083/docs |
| Kafka UI | http://localhost:8085 |
| Kafka host listener | localhost:9092 |
| PostgreSQL | localhost:5432 |

## Resolve host-port conflicts

Every published port can be overridden without changing Compose. For example:

```bash
POSTGRES_PORT=5433 DASHBOARD_PORT=3002 docker compose up -d --build
POSTGRES_PORT=5433 DASHBOARD_PORT=3002 docker compose ps
```

The dashboard would then be available at `http://localhost:3002`. Put overrides in `.env` if they should persist between commands.

## Useful commands

```bash
docker compose logs -f transaction-service market-data-service analytics-service dashboard
docker compose restart market-data-service
docker compose down
```

`docker compose down` preserves the PostgreSQL volume. Use `docker compose down -v` only when intentionally deleting local data and reseeding the demonstration portfolio.

## Demonstration data

Fresh databases receive portfolio `11111111-1111-1111-1111-111111111111` and five synthetic securities. The smoke script is safe to rerun: it creates a first trade only when the demo portfolio has no transactions, publishes a manual price, refreshes aggregate analytics, and checks that the result contains observations.
