# API Examples

The transaction service listens on `http://localhost:8081` by default.

## Create a portfolio

```bash
curl -X POST http://localhost:8081/api/v1/portfolios \
  -H 'Content-Type: application/json' \
  -d '{
    "name": "Balanced Growth",
    "ownerName": "Demo Investor",
    "baseCurrency": "USD",
    "initialCash": 1000000
  }'
```

## Register a synthetic security

```bash
curl -X POST http://localhost:8081/api/v1/securities \
  -H 'Content-Type: application/json' \
  -d '{
    "symbol": "SYN001",
    "name": "Synthetic Technology 001",
    "sector": "Technology",
    "currency": "USD"
  }'
```

## Submit a buy

Replace the IDs with values returned by the preceding requests.

```bash
curl -X POST http://localhost:8081/api/v1/portfolios/PORTFOLIO_ID/transactions \
  -H 'Content-Type: application/json' \
  -d '{
    "securityId": "SECURITY_ID",
    "side": "BUY",
    "quantity": 25,
    "price": 102.50
  }'
```

Business-rule failures such as insufficient cash are stored and returned with status `REJECTED`. Invalid request shapes return an RFC 9457-style problem response.

## Read state

```bash
curl http://localhost:8081/api/v1/portfolios/PORTFOLIO_ID
curl http://localhost:8081/api/v1/portfolios/PORTFOLIO_ID/positions
curl 'http://localhost:8081/api/v1/portfolios/PORTFOLIO_ID/transactions?limit=50'
curl http://localhost:8081/actuator/health
```

## Record a market price

The market-data service listens on `http://localhost:8082`. Replace `SECURITY_ID` with a registered synthetic security.

```bash
curl -X POST http://localhost:8082/api/v1/market-prices \
  -H 'Content-Type: application/json' \
  -d '{
    "securityId": "SECURITY_ID",
    "price": 104.75,
    "source": "MANUAL_DEMO"
  }'
```

## Read market data

```bash
curl 'http://localhost:8082/api/v1/market-prices/latest?limit=100'
curl http://localhost:8082/api/v1/market-prices/SECURITY_ID/latest
curl 'http://localhost:8082/api/v1/market-prices/SECURITY_ID/history?limit=250'
curl http://localhost:8082/actuator/health
```

## Refresh portfolio analytics

The analytics service listens on `http://localhost:8083`.

```bash
curl -X POST \
  'http://localhost:8083/api/v1/analytics/portfolios/PORTFOLIO_ID/refresh?start_date=2025-08-01&end_date=2025-11-30'
```

## Compare analytics query paths

```bash
curl \
  'http://localhost:8083/api/v1/analytics/portfolios/PORTFOLIO_ID?start_date=2025-08-01&end_date=2025-11-30&source=raw'

curl \
  'http://localhost:8083/api/v1/analytics/portfolios/PORTFOLIO_ID?start_date=2025-08-01&end_date=2025-11-30&source=aggregated'
```

Both responses include the history and cumulative return, annualized volatility, Sharpe ratio, and maximum drawdown. The default annualization factor is 252 periods per year.
