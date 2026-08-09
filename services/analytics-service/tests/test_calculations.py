from datetime import date
from decimal import Decimal
from unittest import TestCase
from uuid import UUID

from portfolio_analytics.calculations import (
    annualized_volatility,
    calculate_metrics,
    maximum_drawdown,
    sharpe_ratio,
    simple_returns,
)
from portfolio_analytics.domain import DailyValue


PORTFOLIO_ID = UUID("10000000-0000-0000-0000-000000000001")


def point(day: int, value: str) -> DailyValue:
    total = Decimal(value)
    return DailyValue(PORTFOLIO_ID, date(2025, 8, day), total, total, Decimal("0"))


class CalculationTests(TestCase):
    def test_returns_volatility_sharpe_and_drawdown(self) -> None:
        history = [point(1, "100"), point(2, "110"), point(3, "99"), point(4, "120")]

        metrics = calculate_metrics(history, annual_risk_free_rate=0.0, periods_per_year=252)

        self.assertEqual(metrics.observation_count, 4)
        self.assertAlmostEqual(metrics.cumulative_return, 0.20)
        self.assertAlmostEqual(metrics.maximum_drawdown, 0.10)
        self.assertGreater(metrics.annualized_volatility, 0.0)
        self.assertIsNotNone(metrics.sharpe_ratio)
        self.assertEqual(metrics.peak_value, Decimal("120"))
        self.assertEqual(metrics.ending_value, Decimal("120"))

    def test_constant_values_have_zero_volatility_and_undefined_sharpe(self) -> None:
        returns = simple_returns([Decimal("100"), Decimal("100"), Decimal("100")])

        self.assertEqual(annualized_volatility(returns), 0.0)
        self.assertIsNone(sharpe_ratio(returns))
        self.assertEqual(maximum_drawdown([Decimal("100"), Decimal("100")]), 0.0)

    def test_negative_or_zero_portfolio_values_are_rejected(self) -> None:
        with self.assertRaisesRegex(ValueError, "must be positive"):
            simple_returns([Decimal("100"), Decimal("0")])
        with self.assertRaisesRegex(ValueError, "must be positive"):
            maximum_drawdown([Decimal("100"), Decimal("-1")])

    def test_history_is_sorted_before_metrics_are_computed(self) -> None:
        metrics = calculate_metrics([point(3, "120"), point(1, "100"), point(2, "110")])
        self.assertAlmostEqual(metrics.cumulative_return, 0.20)

