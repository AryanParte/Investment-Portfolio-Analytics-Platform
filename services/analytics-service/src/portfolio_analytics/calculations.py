from __future__ import annotations

import math
import statistics
from collections.abc import Sequence
from datetime import UTC, datetime
from decimal import Decimal

from portfolio_analytics.domain import DailyValue, PerformanceMetrics


def simple_returns(values: Sequence[Decimal]) -> list[float]:
    """Return period-over-period simple returns, rejecting non-positive values."""
    if any(value <= 0 for value in values):
        raise ValueError("portfolio values must be positive")
    return [float(current / previous - 1) for previous, current in zip(values, values[1:])]


def annualized_volatility(returns: Sequence[float], periods_per_year: int = 252) -> float:
    """Annualize sample standard deviation; fewer than two returns have zero volatility."""
    if periods_per_year <= 0:
        raise ValueError("periods_per_year must be positive")
    if len(returns) < 2:
        return 0.0
    return statistics.stdev(returns) * math.sqrt(periods_per_year)


def sharpe_ratio(
    returns: Sequence[float],
    annual_risk_free_rate: float = 0.0,
    periods_per_year: int = 252,
) -> float | None:
    """Calculate annualized Sharpe using a simple per-period risk-free rate."""
    volatility = annualized_volatility(returns, periods_per_year)
    if volatility == 0.0 or not returns:
        return None
    excess_mean = statistics.fmean(returns) - annual_risk_free_rate / periods_per_year
    return excess_mean * periods_per_year / volatility


def maximum_drawdown(values: Sequence[Decimal]) -> float:
    """Return maximum peak-to-trough loss as a positive fraction."""
    if not values:
        raise ValueError("at least one value is required")
    if any(value <= 0 for value in values):
        raise ValueError("portfolio values must be positive")
    peak = values[0]
    worst = Decimal("0")
    for value in values:
        peak = max(peak, value)
        drawdown = (peak - value) / peak
        worst = max(worst, drawdown)
    return float(worst)


def calculate_metrics(
    history: Sequence[DailyValue],
    annual_risk_free_rate: float = 0.0,
    periods_per_year: int = 252,
) -> PerformanceMetrics:
    if not history:
        raise ValueError("at least one daily portfolio value is required")
    ordered = sorted(history, key=lambda point: point.value_date)
    values = [point.total_value for point in ordered]
    returns = simple_returns(values)
    cumulative = float(values[-1] / values[0] - 1) if len(values) > 1 else 0.0
    return PerformanceMetrics(
        observation_count=len(values),
        cumulative_return=cumulative,
        annualized_volatility=annualized_volatility(returns, periods_per_year),
        sharpe_ratio=sharpe_ratio(returns, annual_risk_free_rate, periods_per_year),
        maximum_drawdown=maximum_drawdown(values),
        peak_value=max(values),
        ending_value=values[-1],
        calculated_at=datetime.now(UTC),
    )

