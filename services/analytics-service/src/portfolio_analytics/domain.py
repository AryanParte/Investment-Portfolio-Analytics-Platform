from __future__ import annotations

from dataclasses import dataclass
from datetime import date, datetime
from decimal import Decimal
from uuid import UUID


@dataclass(frozen=True, slots=True)
class DailyValue:
    portfolio_id: UUID
    value_date: date
    total_value: Decimal
    cash_value: Decimal
    holdings_value: Decimal


@dataclass(frozen=True, slots=True)
class PerformanceMetrics:
    observation_count: int
    cumulative_return: float
    annualized_volatility: float
    sharpe_ratio: float | None
    maximum_drawdown: float
    peak_value: Decimal
    ending_value: Decimal
    calculated_at: datetime

