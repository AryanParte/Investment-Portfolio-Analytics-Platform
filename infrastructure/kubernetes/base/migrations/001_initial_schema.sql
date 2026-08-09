CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE securities (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    symbol VARCHAR(20) NOT NULL UNIQUE,
    name VARCHAR(160) NOT NULL,
    sector VARCHAR(80) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'USD',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE portfolios (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    owner_name VARCHAR(120) NOT NULL,
    base_currency CHAR(3) NOT NULL DEFAULT 'USD',
    initial_cash NUMERIC(20, 4) NOT NULL CHECK (initial_cash >= 0),
    cash_balance NUMERIC(20, 4) NOT NULL CHECK (cash_balance >= 0),
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TYPE transaction_side AS ENUM ('BUY', 'SELL');
CREATE TYPE transaction_status AS ENUM ('PENDING', 'PROCESSED', 'REJECTED');

CREATE TABLE transactions (
    id UUID PRIMARY KEY,
    portfolio_id UUID NOT NULL REFERENCES portfolios(id),
    security_id UUID NOT NULL REFERENCES securities(id),
    side transaction_side NOT NULL,
    quantity NUMERIC(20, 6) NOT NULL CHECK (quantity > 0),
    price NUMERIC(20, 6) NOT NULL CHECK (price > 0),
    status transaction_status NOT NULL DEFAULT 'PENDING',
    rejection_reason TEXT,
    occurred_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE positions (
    portfolio_id UUID NOT NULL REFERENCES portfolios(id),
    security_id UUID NOT NULL REFERENCES securities(id),
    quantity NUMERIC(20, 6) NOT NULL,
    average_cost NUMERIC(20, 6) NOT NULL CHECK (average_cost >= 0),
    realized_pnl NUMERIC(20, 6) NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (portfolio_id, security_id)
);

CREATE TABLE market_prices (
    security_id UUID NOT NULL REFERENCES securities(id),
    price NUMERIC(20, 6) NOT NULL CHECK (price > 0),
    observed_at TIMESTAMPTZ NOT NULL,
    source VARCHAR(40) NOT NULL DEFAULT 'SIMULATOR',
    PRIMARY KEY (security_id, observed_at)
);

CREATE TABLE portfolio_daily_values (
    portfolio_id UUID NOT NULL REFERENCES portfolios(id),
    value_date DATE NOT NULL,
    total_value NUMERIC(20, 4) NOT NULL,
    cash_value NUMERIC(20, 4) NOT NULL,
    holdings_value NUMERIC(20, 4) NOT NULL,
    calculated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (portfolio_id, value_date)
);

CREATE INDEX idx_transactions_portfolio_time
    ON transactions (portfolio_id, occurred_at DESC);
CREATE INDEX idx_transactions_security_time
    ON transactions (security_id, occurred_at DESC);
CREATE INDEX idx_transactions_status
    ON transactions (status) WHERE status = 'PENDING';
CREATE INDEX idx_market_prices_security_time
    ON market_prices (security_id, observed_at DESC);
CREATE INDEX idx_daily_values_portfolio_date
    ON portfolio_daily_values (portfolio_id, value_date DESC);

