from __future__ import annotations

from collections.abc import Sequence
from datetime import date
from decimal import Decimal
from uuid import UUID

from psycopg.rows import dict_row
from psycopg_pool import ConnectionPool

from portfolio_analytics.domain import DailyValue


RAW_HISTORY_SQL = """
WITH requested_dates AS (
    SELECT generate_series(%(start_date)s::date, %(end_date)s::date, '1 day')::date AS value_date
), portfolio_base AS (
    SELECT id, initial_cash
    FROM portfolios
    WHERE id = %(portfolio_id)s
), daily_cash AS (
    SELECT d.value_date,
           p.initial_cash + COALESCE(SUM(
               CASE t.side
                   WHEN 'BUY' THEN -(t.quantity * t.price)
                   WHEN 'SELL' THEN (t.quantity * t.price)
               END
           ) FILTER (WHERE t.status = 'PROCESSED' AND t.occurred_at < d.value_date + INTERVAL '1 day'), 0) AS cash_value
    FROM requested_dates d
    CROSS JOIN portfolio_base p
    LEFT JOIN transactions t ON t.portfolio_id = p.id
    GROUP BY d.value_date, p.initial_cash
), daily_positions AS (
    SELECT d.value_date,
           t.security_id,
           SUM(CASE t.side WHEN 'BUY' THEN t.quantity ELSE -t.quantity END) AS quantity
    FROM requested_dates d
    JOIN transactions t
      ON t.portfolio_id = %(portfolio_id)s
     AND t.status = 'PROCESSED'
     AND t.occurred_at < d.value_date + INTERVAL '1 day'
    GROUP BY d.value_date, t.security_id
), valued_positions AS (
    SELECT dp.value_date,
           COALESCE(SUM(dp.quantity * price.price), 0) AS holdings_value
    FROM daily_positions dp
    LEFT JOIN LATERAL (
        SELECT mp.price
        FROM market_prices mp
        WHERE mp.security_id = dp.security_id
          AND mp.observed_at < dp.value_date + INTERVAL '1 day'
        ORDER BY mp.observed_at DESC
        LIMIT 1
    ) price ON TRUE
    GROUP BY dp.value_date
)
SELECT %(portfolio_id)s::uuid AS portfolio_id,
       dc.value_date,
       (dc.cash_value + COALESCE(vp.holdings_value, 0))::numeric(20, 4) AS total_value,
       dc.cash_value::numeric(20, 4) AS cash_value,
       COALESCE(vp.holdings_value, 0)::numeric(20, 4) AS holdings_value
FROM daily_cash dc
LEFT JOIN valued_positions vp USING (value_date)
ORDER BY dc.value_date
"""

AGGREGATED_HISTORY_SQL = """
SELECT portfolio_id, value_date, total_value, cash_value, holdings_value
FROM portfolio_daily_values
WHERE portfolio_id = %(portfolio_id)s
  AND value_date BETWEEN %(start_date)s AND %(end_date)s
ORDER BY value_date
"""


class AnalyticsRepository:
    def __init__(self, pool: ConnectionPool) -> None:
        self._pool = pool

    def portfolio_exists(self, portfolio_id: UUID) -> bool:
        with self._pool.connection() as connection, connection.cursor() as cursor:
            cursor.execute("SELECT EXISTS(SELECT 1 FROM portfolios WHERE id = %s)", (portfolio_id,))
            row = cursor.fetchone()
            return bool(row and row[0])

    def raw_history(self, portfolio_id: UUID, start_date: date, end_date: date) -> list[DailyValue]:
        return self._history(RAW_HISTORY_SQL, portfolio_id, start_date, end_date)

    def aggregated_history(self, portfolio_id: UUID, start_date: date, end_date: date) -> list[DailyValue]:
        return self._history(AGGREGATED_HISTORY_SQL, portfolio_id, start_date, end_date)

    def replace_aggregates(self, portfolio_id: UUID, history: Sequence[DailyValue]) -> int:
        if not history:
            return 0
        rows = [
            (point.portfolio_id, point.value_date, point.total_value, point.cash_value, point.holdings_value)
            for point in history
        ]
        with self._pool.connection() as connection, connection.cursor() as cursor:
            cursor.executemany(
                """
                INSERT INTO portfolio_daily_values
                    (portfolio_id, value_date, total_value, cash_value, holdings_value, calculated_at)
                VALUES (%s, %s, %s, %s, %s, NOW())
                ON CONFLICT (portfolio_id, value_date) DO UPDATE SET
                    total_value = EXCLUDED.total_value,
                    cash_value = EXCLUDED.cash_value,
                    holdings_value = EXCLUDED.holdings_value,
                    calculated_at = NOW()
                """,
                rows,
            )
        return len(rows)

    def _history(self, sql: str, portfolio_id: UUID, start_date: date, end_date: date) -> list[DailyValue]:
        parameters = {
            "portfolio_id": portfolio_id,
            "start_date": start_date,
            "end_date": end_date,
        }
        with self._pool.connection() as connection, connection.cursor(row_factory=dict_row) as cursor:
            cursor.execute(sql, parameters)
            return [self._to_daily_value(row) for row in cursor.fetchall()]

    @staticmethod
    def _to_daily_value(row: dict[str, object]) -> DailyValue:
        return DailyValue(
            portfolio_id=UUID(str(row["portfolio_id"])),
            value_date=row["value_date"],  # type: ignore[arg-type]
            total_value=Decimal(str(row["total_value"])),
            cash_value=Decimal(str(row["cash_value"])),
            holdings_value=Decimal(str(row["holdings_value"])),
        )

