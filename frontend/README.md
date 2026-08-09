# Portfolio Intelligence Dashboard

Responsive React 19 / TypeScript dashboard for portfolio performance, positions, risk metrics, and recent transaction activity.

## Data behavior

The dashboard requests portfolio data from the three local APIs concurrently. If the portfolio ID is absent or any service is unavailable, it switches to an explicitly labeled synthetic dataset so the project remains demonstrable.

Copy `.env.example` to `.env.local` and set a portfolio ID returned by the transaction service to enable live mode.

## Run

```bash
pnpm install
pnpm run dev
```

The default URL is `http://localhost:3000`; the development server selects another local port if that port is occupied. Verify a production build with `pnpm run build` and run rendered-output tests with `pnpm test`.

## Views

- Net asset value and total P&L.
- Sharpe ratio, volatility, and maximum drawdown.
- Portfolio value history.
- Current positions with latest prices and unrealized P&L.
- Recent buy/sell activity.
- Live/demo connection state and manual refresh.

The dashboard contains simulated financial data and is not an investment product.

