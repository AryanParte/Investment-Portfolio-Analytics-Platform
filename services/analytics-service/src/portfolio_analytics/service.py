from __future__ import annotations

from dataclasses import dataclass
from datetime import date
from typing import Literal
from uuid import UUID

from portfolio_analytics.calculations import calculate_metrics
from portfolio_analytics.domain import DailyValue, PerformanceMetrics
from portfolio_analytics.repository import AnalyticsRepository

HistorySource = Literal["raw", "aggregated"]


class PortfolioNotFoundError(LookupError):
    pass


class AnalyticsUnavailableError(LookupError):
    pass


@dataclass(frozen=True, slots=True)
class AnalyticsResult:
    portfolio_id: UUID
    source: HistorySource
    start_date: date
    end_date: date
    metrics: PerformanceMetrics
    history: list[DailyValue]


class AnalyticsService:
    def __init__(self, repository: AnalyticsRepository) -> None:
        self._repository = repository

    def analyze(
        self,
        portfolio_id: UUID,
        start_date: date,
        end_date: date,
        source: HistorySource,
        annual_risk_free_rate: float,
        periods_per_year: int,
    ) -> AnalyticsResult:
        self._validate_range(start_date, end_date)
        if not self._repository.portfolio_exists(portfolio_id):
            raise PortfolioNotFoundError(f"Portfolio not found: {portfolio_id}")
        history = (
            self._repository.raw_history(portfolio_id, start_date, end_date)
            if source == "raw"
            else self._repository.aggregated_history(portfolio_id, start_date, end_date)
        )
        if not history:
            raise AnalyticsUnavailableError(
                f"No {source} portfolio values exist for the requested date range"
            )
        return AnalyticsResult(
            portfolio_id=portfolio_id,
            source=source,
            start_date=start_date,
            end_date=end_date,
            metrics=calculate_metrics(history, annual_risk_free_rate, periods_per_year),
            history=history,
        )

    def refresh(self, portfolio_id: UUID, start_date: date, end_date: date) -> int:
        self._validate_range(start_date, end_date)
        if not self._repository.portfolio_exists(portfolio_id):
            raise PortfolioNotFoundError(f"Portfolio not found: {portfolio_id}")
        raw = self._repository.raw_history(portfolio_id, start_date, end_date)
        return self._repository.replace_aggregates(portfolio_id, raw)

    @staticmethod
    def _validate_range(start_date: date, end_date: date) -> None:
        if start_date > end_date:
            raise ValueError("start_date must not be after end_date")
        if (end_date - start_date).days > 3660:
            raise ValueError("date range cannot exceed 10 years")

