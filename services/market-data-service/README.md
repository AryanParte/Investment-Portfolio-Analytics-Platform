# Market Data Service

Spring Boot service for synthetic price generation, price history, and Kafka market-price events.

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/v1/market-prices` | Record a manual/synthetic price tick |
| `GET` | `/api/v1/market-prices/latest` | Retrieve the latest price per security |
| `GET` | `/api/v1/market-prices/{securityId}/latest` | Retrieve one latest price |
| `GET` | `/api/v1/market-prices/{securityId}/history` | Retrieve recent price history |

## Simulator

The simulator is disabled by default. Enable it using:

```bash
MARKET_SIMULATOR_ENABLED=true mvn spring-boot:run
```

It generates a bounded batch every five seconds by default and pages across the security universe. Prices follow a configurable geometric random walk and have a one-cent floor. Configure behavior with:

- `MARKET_SIMULATOR_BATCH_SIZE`
- `MARKET_SIMULATOR_INTERVAL_MS`
- `MARKET_SIMULATOR_DRIFT`
- `MARKET_SIMULATOR_VOLATILITY`

Price events are published to `market.prices.v1` after the surrounding database transaction commits. The service targets Java 21 and listens on port `8082`.

