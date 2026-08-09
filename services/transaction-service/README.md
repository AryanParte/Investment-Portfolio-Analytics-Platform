# Transaction Service

Spring Boot service responsible for portfolios, securities, transaction validation, cash balances, and positions.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/v1/portfolios` | Create a portfolio with starting cash |
| `GET` | `/api/v1/portfolios/{id}` | Retrieve a portfolio |
| `POST` | `/api/v1/securities` | Register a synthetic security |
| `POST` | `/api/v1/portfolios/{id}/transactions` | Submit a buy or sell |
| `GET` | `/api/v1/portfolios/{id}/positions` | List positions |
| `GET` | `/api/v1/portfolios/{id}/transactions` | List recent transactions |

## Accounting behavior

- Buys decrease cash and update weighted-average cost.
- Sells increase cash and update realized profit/loss.
- Buys without sufficient cash and sells without sufficient quantity are persisted as rejected transactions.
- A database row lock plus optimistic version check protects portfolio cash from concurrent modification.
- Terminal events are published to `portfolio.transactions.v1` after the database transaction commits.

## Run

From this directory, with PostgreSQL and Kafka available:

```bash
mvn spring-boot:run
```

Run unit tests with `mvn test`. The service targets Java 21.

