from datetime import UTC, date, datetime
from decimal import Decimal
from uuid import UUID

from fastapi.testclient import TestClient

from portfolio_analytics.domain import DailyValue, PerformanceMetrics
from portfolio_analytics.main import create_app
from portfolio_analytics.service import AnalyticsResult, PortfolioNotFoundError


PORTFOLIO_ID = UUID("10000000-0000-0000-0000-000000000001")


class FakeAnalyticsService:
    def __init__(self) -> None:
        self.missing = False

    def analyze(
        self,
        portfolio_id: UUID,
        start_date: date,
        end_date: date,
        source: str,
        annual_risk_free_rate: float,
        periods_per_year: int,
    ) -> AnalyticsResult:
        if self.missing:
            raise PortfolioNotFoundError(f"Portfolio not found: {portfolio_id}")
        history = [
            DailyValue(portfolio_id, start_date, Decimal("1000"), Decimal("400"), Decimal("600")),
            DailyValue(portfolio_id, end_date, Decimal("1100"), Decimal("400"), Decimal("700")),
        ]
        metrics = PerformanceMetrics(
            observation_count=2,
            cumulative_return=0.1,
            annualized_volatility=0.0,
            sharpe_ratio=None,
            maximum_drawdown=0.0,
            peak_value=Decimal("1100"),
            ending_value=Decimal("1100"),
            calculated_at=datetime(2025, 8, 31, tzinfo=UTC),
        )
        return AnalyticsResult(
            portfolio_id, source, start_date, end_date, metrics, history  # type: ignore[arg-type]
        )

    def refresh(self, portfolio_id: UUID, start_date: date, end_date: date) -> int:
        return 31


def test_analytics_endpoint_serializes_metrics_and_history() -> None:
    service = FakeAnalyticsService()
    with TestClient(create_app(service)) as client:  # type: ignore[arg-type]
        response = client.get(
            f"/api/v1/analytics/portfolios/{PORTFOLIO_ID}",
            params={"start_date": "2025-08-01", "end_date": "2025-08-31", "source": "raw"},
        )

    assert response.status_code == 200
    payload = response.json()
    assert payload["source"] == "raw"
    assert payload["metrics"]["cumulative_return"] == 0.1
    assert payload["metrics"]["sharpe_ratio"] is None
    assert len(payload["history"]) == 2


def test_refresh_endpoint_reports_materialized_rows() -> None:
    with TestClient(create_app(FakeAnalyticsService())) as client:  # type: ignore[arg-type]
        response = client.post(
            f"/api/v1/analytics/portfolios/{PORTFOLIO_ID}/refresh",
            params={"start_date": "2025-08-01", "end_date": "2025-08-31"},
        )

    assert response.status_code == 200
    assert response.json()["rows_upserted"] == 31


def test_missing_portfolio_maps_to_not_found() -> None:
    service = FakeAnalyticsService()
    service.missing = True
    with TestClient(create_app(service)) as client:  # type: ignore[arg-type]
        response = client.get(
            f"/api/v1/analytics/portfolios/{PORTFOLIO_ID}",
            params={"start_date": "2025-08-01", "end_date": "2025-08-31"},
        )

    assert response.status_code == 404


def test_invalid_query_parameters_are_rejected() -> None:
    with TestClient(create_app(FakeAnalyticsService())) as client:  # type: ignore[arg-type]
        response = client.get(
            f"/api/v1/analytics/portfolios/{PORTFOLIO_ID}",
            params={
                "start_date": "2025-08-01",
                "end_date": "2025-08-31",
                "periods_per_year": 0,
            },
        )

    assert response.status_code == 422

