"use client";

import { useCallback, useEffect, useMemo, useState } from "react";
import { demoData, loadDashboard } from "../lib/api";
import type { DashboardData } from "../lib/api";

const money = new Intl.NumberFormat("en-US", { style: "currency", currency: "USD", maximumFractionDigits: 0 });
const number = new Intl.NumberFormat("en-US", { maximumFractionDigits: 2 });
const percent = (value: number) => `${(value * 100).toFixed(2)}%`;

function assetName(securityId: string, data: DashboardData) {
  return data.prices.find((price) => price.securityId === securityId)?.symbol ?? securityId.slice(0, 8).toUpperCase();
}

function ValueChart({ values }: { values: number[] }) {
  const min = Math.min(...values);
  const max = Math.max(...values);
  const span = Math.max(max - min, 1);
  return (
    <div className="value-chart" role="img" aria-label="Portfolio value history">
      {values.map((value, index) => (
        <div className="chart-column" key={`${value}-${index}`}>
          <div className="chart-bar" style={{ height: `${28 + ((value - min) / span) * 72}%` }} />
        </div>
      ))}
    </div>
  );
}

export function Dashboard() {
  const [data, setData] = useState<DashboardData>(demoData);
  const [mode, setMode] = useState<"loading" | "live" | "demo">("loading");
  const [updatedAt, setUpdatedAt] = useState<Date | null>(null);

  const refresh = useCallback(async () => {
    setMode("loading");
    try {
      setData(await loadDashboard());
      setMode("live");
    } catch {
      setData(demoData);
      setMode("demo");
    } finally {
      setUpdatedAt(new Date());
    }
  }, []);

  useEffect(() => { void refresh(); }, [refresh]);

  const holdings = useMemo(() => data.positions.map((position) => {
    const latest = data.prices.find((price) => price.securityId === position.securityId)?.price ?? position.averageCost;
    const marketValue = position.quantity * latest;
    return { ...position, symbol: assetName(position.securityId, data), latest, marketValue, unrealized: marketValue - position.quantity * position.averageCost };
  }).sort((a, b) => b.marketValue - a.marketValue), [data]);
  const holdingsValue = holdings.reduce((total, item) => total + item.marketValue, 0);
  const totalValue = data.analytics.metrics.ending_value || data.portfolio.cashBalance + holdingsValue;
  const totalPnl = totalValue - data.portfolio.initialCash;

  return (
    <main className="app-shell">
      <header className="topbar">
        <div className="brand"><span className="brand-mark">PI</span><span>PORTFOLIO <b>INTELLIGENCE</b></span></div>
        <nav aria-label="Primary navigation"><a className="active" href="#overview">Overview</a><a href="#holdings">Holdings</a><a href="#activity">Activity</a></nav>
        <div className="header-actions">
          <span className={`system-pill ${mode}`}><i />{mode === "live" ? "Services live" : mode === "loading" ? "Connecting" : "Demo dataset"}</span>
          <button className="refresh-button" onClick={() => void refresh()} disabled={mode === "loading"}>Refresh</button>
        </div>
      </header>

      <section className="content" id="overview">
        {mode === "demo" && <div className="notice"><span>SIMULATED VIEW</span> Connect the local services and set <code>NEXT_PUBLIC_PORTFOLIO_ID</code> to display live data.</div>}
        <div className="page-heading">
          <div><p className="eyebrow">INVESTMENT PORTFOLIO / 90 DAY VIEW</p><h1>{data.portfolio.name}</h1><p>Risk-adjusted performance and real-time position intelligence.</p></div>
          <div className="timestamp">LAST REFRESH<br/><strong>{updatedAt ? updatedAt.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit", second: "2-digit" }) : "—"}</strong></div>
        </div>

        <div className="metrics-grid">
          <article className="metric primary"><div className="metric-label">NET ASSET VALUE <span>USD</span></div><strong>{money.format(totalValue)}</strong><div className="metric-foot positive">+{percent(data.analytics.metrics.cumulative_return)} <span>period return</span></div></article>
          <article className="metric"><div className="metric-label">TOTAL P&amp;L</div><strong className={totalPnl >= 0 ? "positive" : "negative"}>{money.format(totalPnl)}</strong><div className="metric-foot">Realized + unrealized</div></article>
          <article className="metric"><div className="metric-label">SHARPE RATIO</div><strong>{data.analytics.metrics.sharpe_ratio?.toFixed(2) ?? "—"}</strong><div className="metric-foot">Risk-adjusted return</div></article>
          <article className="metric"><div className="metric-label">MAX DRAWDOWN</div><strong className="negative">-{percent(data.analytics.metrics.maximum_drawdown)}</strong><div className="metric-foot">Peak-to-trough loss</div></article>
        </div>

        <div className="main-grid">
          <article className="panel performance-panel">
            <div className="panel-head"><div><p className="eyebrow">PORTFOLIO VALUE</p><h2>Performance trajectory</h2></div><span className="range-chip">90D</span></div>
            <ValueChart values={data.analytics.history.map((point) => Number(point.total_value))} />
            <div className="chart-axis"><span>{data.analytics.history[0]?.value_date ?? "Start"}</span><span>{data.analytics.history.at(-1)?.value_date ?? "Today"}</span></div>
          </article>
          <article className="panel risk-panel">
            <div className="panel-head"><div><p className="eyebrow">RISK PROFILE</p><h2>Exposure monitor</h2></div></div>
            <div className="risk-row"><span>Annualized volatility</span><strong>{percent(data.analytics.metrics.annualized_volatility)}</strong></div>
            <div className="risk-meter"><i style={{ width: `${Math.min(data.analytics.metrics.annualized_volatility * 250, 100)}%` }} /></div>
            <div className="risk-row"><span>Invested capital</span><strong>{percent(holdingsValue / Math.max(totalValue, 1))}</strong></div>
            <div className="risk-meter amber"><i style={{ width: `${Math.min((holdingsValue / Math.max(totalValue, 1)) * 100, 100)}%` }} /></div>
            <div className="risk-summary"><div><span>Cash reserve</span><strong>{money.format(data.portfolio.cashBalance)}</strong></div><div><span>Observations</span><strong>{data.analytics.metrics.observation_count}</strong></div></div>
          </article>
        </div>

        <div className="lower-grid">
          <article className="panel table-panel" id="holdings">
            <div className="panel-head"><div><p className="eyebrow">CURRENT BOOK</p><h2>Top holdings</h2></div><span className="count">{holdings.length} positions</span></div>
            <div className="table-wrap"><table><thead><tr><th>Security</th><th>Quantity</th><th>Avg. cost</th><th>Market value</th><th>Unrealized P&amp;L</th></tr></thead><tbody>{holdings.slice(0, 6).map((item) => <tr key={item.securityId}><td><b>{item.symbol}</b><small>{item.securityId.slice(0, 12)}</small></td><td>{number.format(item.quantity)}</td><td>{money.format(item.averageCost)}</td><td>{money.format(item.marketValue)}</td><td className={item.unrealized >= 0 ? "positive" : "negative"}>{item.unrealized >= 0 ? "+" : ""}{money.format(item.unrealized)}</td></tr>)}</tbody></table></div>
          </article>
          <article className="panel activity-panel" id="activity">
            <div className="panel-head"><div><p className="eyebrow">EVENT STREAM</p><h2>Recent activity</h2></div><span className="pulse"><i /> LIVE</span></div>
            <div className="activity-list">{data.transactions.slice(0, 5).map((tx) => <div className="activity-item" key={tx.id}><span className={`side ${tx.side.toLowerCase()}`}>{tx.side}</span><div><strong>{assetName(tx.securityId, data)}</strong><small>{number.format(tx.quantity)} @ {money.format(tx.price)}</small></div><time>{new Date(tx.occurredAt).toLocaleDateString("en-US", { month: "short", day: "numeric", timeZone: "UTC" })}</time></div>)}</div>
          </article>
        </div>
      </section>
      <footer><span>PORTFOLIO INTELLIGENCE / SIMULATED FINANCIAL DATA</span><span>JAVA · SPRING BOOT · KAFKA · PYTHON · REACT</span></footer>
    </main>
  );
}
