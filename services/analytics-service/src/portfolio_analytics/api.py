from __future__ import annotations

from datetime import date, datetime
from decimal import Decimal
from typing import Annotated, Literal
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query, Request, status
from pydantic import BaseModel, ConfigDict, Field

from portfolio_analytics.service import (
    AnalyticsResult,
    AnalyticsService,
    AnalyticsUnavailableError,
    PortfolioNotFoundError,
)

router = APIRouter(prefix="/api/v1/analytics", tags=["analytics"])


class DailyValueResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    portfolio_id: UUID
    value_date: date
    total_value: Decimal
    cash_value: Decimal
    holdings_value: Decimal


class MetricsResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    observation_count: int
    cumulative_return: float
    annualized_volatility: float
    sharpe_ratio: float | None
    maximum_drawdown: float
    peak_value: Decimal
    ending_value: Decimal
    calculated_at: datetime


class AnalyticsResponse(BaseModel):
    portfolio_id: UUID
    source: Literal["raw", "aggregated"]
    start_date: date
    end_date: date
    metrics: MetricsResponse
    history: list[DailyValueResponse]

    @classmethod
    def from_result(cls, result: AnalyticsResult) -> "AnalyticsResponse":
        return cls(
            portfolio_id=result.portfolio_id,
            source=result.source,
            start_date=result.start_date,
            end_date=result.end_date,
            metrics=MetricsResponse.model_validate(result.metrics),
            history=[DailyValueResponse.model_validate(point) for point in result.history],
        )


class RefreshResponse(BaseModel):
    portfolio_id: UUID
    rows_upserted: int
    start_date: date
    end_date: date


def get_service(request: Request) -> AnalyticsService:
    return request.app.state.analytics_service


ServiceDependency = Annotated[AnalyticsService, Depends(get_service)]


@router.get("/portfolios/{portfolio_id}", response_model=AnalyticsResponse)
def portfolio_analytics(
    portfolio_id: UUID,
    service: ServiceDependency,
    start_date: date = Query(...),
    end_date: date = Query(...),
    source: Literal["raw", "aggregated"] = Query("aggregated"),
    annual_risk_free_rate: float = Query(0.0, ge=-1.0, le=1.0),
    periods_per_year: int = Query(252, ge=1, le=366),
) -> AnalyticsResponse:
    try:
        result = service.analyze(
            portfolio_id, start_date, end_date, source, annual_risk_free_rate, periods_per_year
        )
        return AnalyticsResponse.from_result(result)
    except PortfolioNotFoundError as error:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(error)) from error
    except AnalyticsUnavailableError as error:
        raise HTTPException(status.HTTP_409_CONFLICT, str(error)) from error
    except ValueError as error:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, str(error)) from error


@router.post("/portfolios/{portfolio_id}/refresh", response_model=RefreshResponse)
def refresh_aggregates(
    portfolio_id: UUID,
    service: ServiceDependency,
    start_date: date = Query(...),
    end_date: date = Query(...),
) -> RefreshResponse:
    try:
        rows = service.refresh(portfolio_id, start_date, end_date)
        return RefreshResponse(
            portfolio_id=portfolio_id,
            rows_upserted=rows,
            start_date=start_date,
            end_date=end_date,
        )
    except PortfolioNotFoundError as error:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(error)) from error
    except ValueError as error:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, str(error)) from error

