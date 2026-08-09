export type Portfolio = {
  id: string;
  name: string;
  ownerName: string;
  baseCurrency: string;
  initialCash: number;
  cashBalance: number;
};

export type Position = {
  portfolioId: string;
  securityId: string;
  quantity: number;
  averageCost: number;
  realizedPnl: number;
};

export type Transaction = {
  id: string;
  securityId: string;
  side: "BUY" | "SELL";
  quantity: number;
  price: number;
  status: "PROCESSED" | "REJECTED";
  occurredAt: string;
};

export type MarketPrice = {
  securityId: string;
  symbol: string;
  price: number;
  observedAt: string;
};

export type DailyValue = {
  value_date: string;
  total_value: number;
  cash_value: number;
  holdings_value: number;
};

export type Analytics = {
  source: "raw" | "aggregated";
  metrics: {
    observation_count: number;
    cumulative_return: number;
    annualized_volatility: number;
    sharpe_ratio: number | null;
    maximum_drawdown: number;
    peak_value: number;
    ending_value: number;
  };
  history: DailyValue[];
};

export type DashboardData = {
  portfolio: Portfolio;
  positions: Position[];
  transactions: Transaction[];
  prices: MarketPrice[];
  analytics: Analytics;
};

const transactionApi = process.env.NEXT_PUBLIC_TRANSACTION_API_URL ?? "http://localhost:8081";
const marketApi = process.env.NEXT_PUBLIC_MARKET_API_URL ?? "http://localhost:8082";
const analyticsApi = process.env.NEXT_PUBLIC_ANALYTICS_API_URL ?? "http://localhost:8083";
const portfolioId = process.env.NEXT_PUBLIC_PORTFOLIO_ID ?? "11111111-1111-1111-1111-111111111111";

async function request<T>(url: string): Promise<T> {
  const response = await fetch(url, { signal: AbortSignal.timeout(3500) });
  if (!response.ok) throw new Error(`${response.status} from ${url}`);
  return response.json() as Promise<T>;
}

export async function loadDashboard(): Promise<DashboardData> {
  const today = new Date();
  const start = new Date(today);
  start.setDate(start.getDate() - 89);
  const range = `start_date=${start.toISOString().slice(0, 10)}&end_date=${today.toISOString().slice(0, 10)}`;
  const [portfolio, positions, transactions, prices, analytics] = await Promise.all([
    request<Portfolio>(`${transactionApi}/api/v1/portfolios/${portfolioId}`),
    request<Position[]>(`${transactionApi}/api/v1/portfolios/${portfolioId}/positions`),
    request<Transaction[]>(`${transactionApi}/api/v1/portfolios/${portfolioId}/transactions?limit=20`),
    request<MarketPrice[]>(`${marketApi}/api/v1/market-prices/latest?limit=1000`),
    request<Analytics>(`${analyticsApi}/api/v1/analytics/portfolios/${portfolioId}?${range}&source=aggregated`),
  ]);
  return { portfolio, positions, transactions, prices, analytics };
}

const historyValues = [1000000, 1008400, 997200, 1022100, 1045800, 1039600, 1067700, 1083200, 1075900, 1112400, 1136800, 1158240];

export const demoData: DashboardData = {
  portfolio: {
    id: "demo-portfolio",
    name: "Balanced Growth",
    ownerName: "Demo Investor",
    baseCurrency: "USD",
    initialCash: 1000000,
    cashBalance: 184320,
  },
  prices: [
    { securityId: "sec-1", symbol: "NVDA", price: 182.41, observedAt: new Date().toISOString() },
    { securityId: "sec-2", symbol: "MSFT", price: 421.83, observedAt: new Date().toISOString() },
    { securityId: "sec-3", symbol: "JPM", price: 294.21, observedAt: new Date().toISOString() },
    { securityId: "sec-4", symbol: "V", price: 347.62, observedAt: new Date().toISOString() },
    { securityId: "sec-5", symbol: "XOM", price: 116.74, observedAt: new Date().toISOString() },
  ],
  positions: [
    { portfolioId: "demo", securityId: "sec-1", quantity: 1150, averageCost: 146.22, realizedPnl: 24180 },
    { portfolioId: "demo", securityId: "sec-2", quantity: 620, averageCost: 382.11, realizedPnl: 8290 },
    { portfolioId: "demo", securityId: "sec-3", quantity: 875, averageCost: 261.35, realizedPnl: 5160 },
    { portfolioId: "demo", securityId: "sec-4", quantity: 510, averageCost: 319.48, realizedPnl: 3440 },
    { portfolioId: "demo", securityId: "sec-5", quantity: 570, averageCost: 109.61, realizedPnl: -820 },
  ],
  transactions: [
    { id: "tx-1", securityId: "sec-1", side: "BUY", quantity: 50, price: 179.82, status: "PROCESSED", occurredAt: "2025-11-28T15:42:00Z" },
    { id: "tx-2", securityId: "sec-4", side: "SELL", quantity: 25, price: 349.10, status: "PROCESSED", occurredAt: "2025-11-27T18:16:00Z" },
    { id: "tx-3", securityId: "sec-2", side: "BUY", quantity: 20, price: 418.57, status: "PROCESSED", occurredAt: "2025-11-26T14:08:00Z" },
    { id: "tx-4", securityId: "sec-5", side: "SELL", quantity: 30, price: 115.92, status: "PROCESSED", occurredAt: "2025-11-25T19:24:00Z" },
  ],
  analytics: {
    source: "aggregated",
    metrics: {
      observation_count: 90,
      cumulative_return: 0.15824,
      annualized_volatility: 0.1842,
      sharpe_ratio: 1.34,
      maximum_drawdown: 0.0718,
      peak_value: 1167800,
      ending_value: 1158240,
    },
    history: historyValues.map((value, index) => ({
      value_date: `2025-${String(index + 1).padStart(2, "0")}-01`,
      total_value: value,
      cash_value: 184320,
      holdings_value: value - 184320,
    })),
  },
};
