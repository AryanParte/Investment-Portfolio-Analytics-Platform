\set ON_ERROR_STOP on
\if :{?raw_runs}
\else
\set raw_runs 3
\endif
\if :{?aggregate_runs}
\else
\set aggregate_runs 50
\endif

DROP TABLE IF EXISTS benchmark_timings;
CREATE TEMP TABLE benchmark_timings (
    query_path text NOT NULL,
    run_number integer NOT NULL,
    elapsed_ms numeric NOT NULL
);

SELECT set_config('benchmark.raw_runs', :'raw_runs', false);
SELECT set_config('benchmark.aggregate_runs', :'aggregate_runs', false);

SELECT COUNT(*) AS benchmark_securities
FROM securities WHERE symbol LIKE 'SIM%';
SELECT COUNT(*) AS benchmark_transactions
FROM transactions WHERE portfolio_id = '33333333-3333-3333-3333-333333333333';
SELECT COUNT(*) AS benchmark_prices
FROM market_prices WHERE source = 'BENCHMARK';

DELETE FROM portfolio_daily_values
WHERE portfolio_id = '33333333-3333-3333-3333-333333333333'
  AND value_date BETWEEN date '2025-12-01' AND date '2025-12-30';

INSERT INTO portfolio_daily_values (
    portfolio_id, value_date, total_value, cash_value, holdings_value, calculated_at
)
WITH requested_dates AS (
    SELECT generate_series(date '2025-12-01', date '2025-12-30', '1 day')::date AS value_date
), portfolio_base AS (
    SELECT id, initial_cash FROM portfolios
    WHERE id = '33333333-3333-3333-3333-333333333333'
), daily_cash AS (
    SELECT d.value_date,
           p.initial_cash + COALESCE(SUM(
               CASE t.side WHEN 'BUY' THEN -(t.quantity * t.price) ELSE t.quantity * t.price END
           ) FILTER (WHERE t.status = 'PROCESSED' AND t.occurred_at < d.value_date + interval '1 day'), 0) AS cash_value
    FROM requested_dates d
    CROSS JOIN portfolio_base p
    LEFT JOIN transactions t ON t.portfolio_id = p.id
    GROUP BY d.value_date, p.initial_cash
), daily_positions AS (
    SELECT d.value_date, t.security_id,
           SUM(CASE t.side WHEN 'BUY' THEN t.quantity ELSE -t.quantity END) AS quantity
    FROM requested_dates d
    JOIN transactions t
      ON t.portfolio_id = '33333333-3333-3333-3333-333333333333'
     AND t.status = 'PROCESSED'
     AND t.occurred_at < d.value_date + interval '1 day'
    GROUP BY d.value_date, t.security_id
), valued_positions AS (
    SELECT dp.value_date, COALESCE(SUM(dp.quantity * price.price), 0) AS holdings_value
    FROM daily_positions dp
    LEFT JOIN LATERAL (
        SELECT mp.price FROM market_prices mp
        WHERE mp.security_id = dp.security_id
          AND mp.observed_at < dp.value_date + interval '1 day'
        ORDER BY mp.observed_at DESC LIMIT 1
    ) price ON TRUE
    GROUP BY dp.value_date
)
SELECT '33333333-3333-3333-3333-333333333333'::uuid,
       dc.value_date,
       (dc.cash_value + COALESCE(vp.holdings_value, 0))::numeric(20, 4),
       dc.cash_value::numeric(20, 4),
       COALESCE(vp.holdings_value, 0)::numeric(20, 4),
       NOW()
FROM daily_cash dc
LEFT JOIN valued_positions vp USING (value_date)
ORDER BY dc.value_date;

DO $benchmark$
DECLARE
    started_at timestamptz;
    run_index integer;
    checksum numeric;
BEGIN
    FOR run_index IN 1..current_setting('benchmark.raw_runs')::integer LOOP
        started_at := clock_timestamp();
        WITH requested_dates AS (
            SELECT generate_series(date '2025-12-01', date '2025-12-30', '1 day')::date AS value_date
        ), portfolio_base AS (
            SELECT id, initial_cash FROM portfolios
            WHERE id = '33333333-3333-3333-3333-333333333333'
        ), daily_cash AS (
            SELECT d.value_date,
                   p.initial_cash + COALESCE(SUM(
                       CASE t.side WHEN 'BUY' THEN -(t.quantity * t.price) ELSE t.quantity * t.price END
                   ) FILTER (WHERE t.status = 'PROCESSED' AND t.occurred_at < d.value_date + interval '1 day'), 0) AS cash_value
            FROM requested_dates d
            CROSS JOIN portfolio_base p
            LEFT JOIN transactions t ON t.portfolio_id = p.id
            GROUP BY d.value_date, p.initial_cash
        ), daily_positions AS (
            SELECT d.value_date, t.security_id,
                   SUM(CASE t.side WHEN 'BUY' THEN t.quantity ELSE -t.quantity END) AS quantity
            FROM requested_dates d
            JOIN transactions t
              ON t.portfolio_id = '33333333-3333-3333-3333-333333333333'
             AND t.status = 'PROCESSED'
             AND t.occurred_at < d.value_date + interval '1 day'
            GROUP BY d.value_date, t.security_id
        ), valued_positions AS (
            SELECT dp.value_date, COALESCE(SUM(dp.quantity * price.price), 0) AS holdings_value
            FROM daily_positions dp
            LEFT JOIN LATERAL (
                SELECT mp.price FROM market_prices mp
                WHERE mp.security_id = dp.security_id
                  AND mp.observed_at < dp.value_date + interval '1 day'
                ORDER BY mp.observed_at DESC LIMIT 1
            ) price ON TRUE
            GROUP BY dp.value_date
        )
        SELECT SUM(dc.cash_value + COALESCE(vp.holdings_value, 0))
        INTO checksum
        FROM daily_cash dc LEFT JOIN valued_positions vp USING (value_date);

        INSERT INTO benchmark_timings VALUES (
            'raw', run_index,
            EXTRACT(epoch FROM (clock_timestamp() - started_at)) * 1000
        );
    END LOOP;

    FOR run_index IN 1..current_setting('benchmark.aggregate_runs')::integer LOOP
        started_at := clock_timestamp();
        SELECT SUM(total_value) INTO checksum
        FROM portfolio_daily_values
        WHERE portfolio_id = '33333333-3333-3333-3333-333333333333'
          AND value_date BETWEEN date '2025-12-01' AND date '2025-12-30';

        INSERT INTO benchmark_timings VALUES (
            'aggregated', run_index,
            EXTRACT(epoch FROM (clock_timestamp() - started_at)) * 1000
        );
    END LOOP;
END
$benchmark$;

\copy (SELECT query_path, COUNT(*) AS runs, ROUND(AVG(elapsed_ms), 3) AS mean_ms, ROUND(percentile_cont(0.5) WITHIN GROUP (ORDER BY elapsed_ms)::numeric, 3) AS median_ms, ROUND(percentile_cont(0.95) WITHIN GROUP (ORDER BY elapsed_ms)::numeric, 3) AS p95_ms FROM benchmark_timings GROUP BY query_path ORDER BY query_path) TO STDOUT WITH CSV HEADER

WITH means AS (
    SELECT query_path, AVG(elapsed_ms) AS mean_ms
    FROM benchmark_timings GROUP BY query_path
)
SELECT ROUND((1 - aggregated.mean_ms / raw.mean_ms) * 100, 6) AS measured_improvement_percent
FROM means raw CROSS JOIN means aggregated
WHERE raw.query_path = 'raw' AND aggregated.query_path = 'aggregated';
