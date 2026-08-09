from __future__ import annotations

import os
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from psycopg_pool import ConnectionPool

from portfolio_analytics.api import router
from portfolio_analytics.repository import AnalyticsRepository
from portfolio_analytics.service import AnalyticsService


def create_app(service: AnalyticsService | None = None) -> FastAPI:
    pool: ConnectionPool | None = None

    @asynccontextmanager
    async def lifespan(app: FastAPI) -> AsyncIterator[None]:
        nonlocal pool
        if service is None:
            pool = ConnectionPool(
                conninfo=os.getenv(
                    "DATABASE_URL",
                    "postgresql://portfolio:portfolio@localhost:5432/portfolio",
                ),
                min_size=int(os.getenv("DATABASE_POOL_MIN_SIZE", "1")),
                max_size=int(os.getenv("DATABASE_POOL_MAX_SIZE", "10")),
                open=False,
            )
            pool.open(wait=True)
            app.state.analytics_service = AnalyticsService(AnalyticsRepository(pool))
        else:
            app.state.analytics_service = service
        yield
        if pool is not None:
            pool.close()

    application = FastAPI(
        title="Portfolio Analytics Service",
        version="0.1.0",
        lifespan=lifespan,
    )
    dashboard_origin = os.getenv("DASHBOARD_ORIGIN", "http://localhost:3000")
    application.add_middleware(
        CORSMiddleware,
        allow_origins=list(dict.fromkeys([dashboard_origin, "http://localhost:3001"])),
        allow_methods=["GET", "POST", "OPTIONS"],
        allow_headers=["Content-Type", "Accept"],
    )
    application.include_router(router)

    @application.get("/health/live", tags=["health"])
    def live() -> dict[str, str]:
        return {"status": "UP"}

    return application


app = create_app()
