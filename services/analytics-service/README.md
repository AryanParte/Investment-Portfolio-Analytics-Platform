# Analytics Service

FastAPI service that reconstructs portfolio history and calculates portfolio performance and risk metrics.

## Metrics

- **Cumulative return:** ending value divided by starting value, minus one.
- **Annualized volatility:** sample standard deviation of simple periodic returns multiplied by the square root of `periods_per_year`.
- **Sharpe ratio:** mean periodic excess return, annualized and divided by annualized volatility. It is `null` when volatility is zero.
- **Maximum drawdown:** largest peak-to-trough loss, returned as a positive fraction.

Portfolio values must be positive. The default annualization factor is 252 and can be changed per request.

## Query paths

`source=raw` reconstructs each calendar-day value from processed transactions, historical prices, and initial cash. It intentionally performs the expensive joins and cumulative calculations needed for a meaningful baseline.

`source=aggregated` reads indexed rows from `portfolio_daily_values`. Use the refresh endpoint to materialize raw results into this table. Phase 8 will benchmark these paths and report the measured improvement.

## Run locally

```bash
python -m venv .venv
. .venv/bin/activate
pip install -e '.[test]'
uvicorn portfolio_analytics.main:app --port 8083 --reload
```

The default database URL is `postgresql://portfolio:portfolio@localhost:5432/portfolio`. Override it with `DATABASE_URL`. Run tests with `pytest`.

## Endpoints

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/v1/analytics/portfolios/{id}` | Calculate metrics from raw or aggregated history |
| `POST` | `/api/v1/analytics/portfolios/{id}/refresh` | Upsert reconstructed values into the aggregate table |
| `GET` | `/health/live` | Liveness check |

