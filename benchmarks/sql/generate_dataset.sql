\set ON_ERROR_STOP on
\if :{?security_count}
\else
\set security_count 10000
\endif
\if :{?transaction_count}
\else
\set transaction_count 1000000
\endif
\if :{?price_months}
\else
\set price_months 13
\endif

\echo Generating :security_count securities, :transaction_count transactions, and :price_months monthly price points per security.
\timing on

INSERT INTO portfolios (
    id, name, owner_name, base_currency, initial_cash, cash_balance, version
)
VALUES (
    '33333333-3333-3333-3333-333333333333',
    'Million Transaction Benchmark',
    'Synthetic Benchmark',
    'USD',
    1000000000000000,
    1000000000000000,
    0
)
ON CONFLICT (id) DO UPDATE SET
    name = EXCLUDED.name,
    initial_cash = EXCLUDED.initial_cash,
    cash_balance = EXCLUDED.cash_balance,
    version = 0,
    updated_at = NOW();

INSERT INTO securities (id, symbol, name, sector, currency)
SELECT md5('benchmark-security-' || security_number)::uuid,
       'SIM' || lpad(security_number::text, 5, '0'),
       'Synthetic Security ' || security_number,
       (ARRAY['Technology', 'Financials', 'Healthcare', 'Industrials', 'Energy'])[
           1 + ((security_number - 1) % 5)
       ],
       'USD'
FROM generate_series(1, :security_count) AS security_number
ON CONFLICT (id) DO UPDATE SET
    symbol = EXCLUDED.symbol,
    name = EXCLUDED.name,
    sector = EXCLUDED.sector;

INSERT INTO transactions (
    id, portfolio_id, security_id, side, quantity, price,
    status, rejection_reason, occurred_at, processed_at, created_at
)
SELECT md5('benchmark-transaction-' || transaction_number)::uuid,
       '33333333-3333-3333-3333-333333333333'::uuid,
       md5('benchmark-security-' || (1 + ((transaction_number - 1) % :security_count)))::uuid,
       CASE WHEN (((transaction_number - 1) / :security_count) % 2) = 0
            THEN 'BUY'::transaction_side ELSE 'SELL'::transaction_side END,
       CASE WHEN (((transaction_number - 1) / :security_count) % 2) = 0
            THEN 10.000000 ELSE 5.000000 END,
       (50 + ((transaction_number * 37) % 450) + ((transaction_number % 100) / 100.0))::numeric(20, 6),
       'PROCESSED'::transaction_status,
       NULL,
       timestamptz '2025-01-01 14:30:00+00'
           + (((transaction_number - 1) % 365) * interval '1 day')
           + (((transaction_number * 17) % 21600) * interval '1 second'),
       timestamptz '2025-01-01 14:30:00+00'
           + (((transaction_number - 1) % 365) * interval '1 day')
           + (((transaction_number * 17) % 21600) * interval '1 second'),
       timestamptz '2025-01-01 14:30:00+00'
           + (((transaction_number - 1) % 365) * interval '1 day')
           + (((transaction_number * 17) % 21600) * interval '1 second')
FROM generate_series(1, :transaction_count) AS transaction_number
ON CONFLICT (id) DO NOTHING;

INSERT INTO market_prices (security_id, price, observed_at, source)
SELECT md5('benchmark-security-' || security_number)::uuid,
       (75 + ((security_number * 13 + month_number * 7) % 425)
           + (month_number / 100.0))::numeric(20, 6),
       timestamptz '2025-01-01 21:00:00+00' + (month_number * interval '1 month'),
       'BENCHMARK'
FROM generate_series(1, :security_count) AS security_number
CROSS JOIN generate_series(0, :price_months - 1) AS month_number
ON CONFLICT (security_id, observed_at) DO UPDATE SET
    price = EXCLUDED.price,
    source = EXCLUDED.source;

INSERT INTO positions (portfolio_id, security_id, quantity, average_cost, realized_pnl, updated_at)
SELECT '33333333-3333-3333-3333-333333333333'::uuid,
       security_id,
       SUM(CASE side WHEN 'BUY' THEN quantity ELSE -quantity END),
       AVG(price) FILTER (WHERE side = 'BUY')::numeric(20, 6),
       0,
       NOW()
FROM transactions
WHERE portfolio_id = '33333333-3333-3333-3333-333333333333'
  AND status = 'PROCESSED'
GROUP BY security_id
ON CONFLICT (portfolio_id, security_id) DO UPDATE SET
    quantity = EXCLUDED.quantity,
    average_cost = EXCLUDED.average_cost,
    realized_pnl = EXCLUDED.realized_pnl,
    updated_at = EXCLUDED.updated_at;

UPDATE portfolios p
SET cash_balance = p.initial_cash + cash.cash_delta,
    version = cash.transaction_count,
    updated_at = NOW()
FROM (
    SELECT SUM(CASE side WHEN 'BUY' THEN -(quantity * price) ELSE quantity * price END) AS cash_delta,
           COUNT(*) AS transaction_count
    FROM transactions
    WHERE portfolio_id = '33333333-3333-3333-3333-333333333333'
      AND status = 'PROCESSED'
) cash
WHERE p.id = '33333333-3333-3333-3333-333333333333';

DELETE FROM portfolio_daily_values
WHERE portfolio_id = '33333333-3333-3333-3333-333333333333';

ANALYZE securities;
ANALYZE transactions;
ANALYZE positions;
ANALYZE market_prices;

SELECT (SELECT COUNT(*) FROM securities WHERE symbol LIKE 'SIM%') AS generated_securities,
       (SELECT COUNT(*) FROM transactions WHERE portfolio_id = '33333333-3333-3333-3333-333333333333') AS generated_transactions,
       (SELECT COUNT(*) FROM market_prices WHERE source = 'BENCHMARK') AS generated_prices;

