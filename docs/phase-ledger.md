# Phase Ledger

This file is the durable handoff between build phases. Each completed phase records scope, verification, decisions, and the next starting point.

## Phase 1 — Foundation

Status: complete (runtime smoke test pending Docker socket access)

Scope:

- Monorepo layout.
- PostgreSQL schema and indexes.
- Kafka event contracts and topic naming.
- Local PostgreSQL/Kafka infrastructure.
- Architecture and operating documentation.

Verification required before completion:

- PASS: `docker compose config --quiet` succeeds.
- PASS: Both JSON event contracts parse successfully.
- PENDING: PostgreSQL and Kafka health checks; the execution sandbox could not access the local Docker socket.
- PENDING: Live schema/index inspection after PostgreSQL initialization for the same reason.

Key decisions:

- PostgreSQL 16 and Apache Kafka in KRaft mode minimize infrastructure while retaining the named résumé technologies.
- Event schemas use JSON for inspectability in a portfolio demonstration.
- Docker Compose is the canonical local runtime; Kubernetes comes after the application path works.
- Benchmarks must preserve raw results and test conditions.

Next phase starting point:

- Generate the transaction-service Spring Boot project.
- Implement portfolios and securities first, then trade submission and position updates.

## Phase 2 — Transaction Service

Status: complete (live PostgreSQL/Kafka smoke test pending Docker socket access)

Delivered:

- Java 21 / Spring Boot transaction-service project.
- REST APIs for portfolios, securities, transactions, and positions.
- JDBC persistence against the Phase 1 PostgreSQL schema.
- Atomic cash and position accounting with row locking and optimistic version checks.
- Weighted-average cost and realized P&L calculations.
- Explicit rejection records for insufficient cash and insufficient position quantity.
- Post-commit Kafka publication using the versioned transaction-event contract.
- Request validation and structured problem responses.

Verification:

- PASS: Maven compilation on OpenJDK 23 targeting Java 21.
- PASS: 3 unit tests, 0 failures and 0 errors.
- PASS: processed-buy cash/average-cost behavior.
- PASS: rejected-buy state-preservation behavior.
- PASS: processed-sell cash/realized-P&L behavior.
- PENDING: live JDBC repository and HTTP smoke test because the execution sandbox cannot access Docker.

Known MVP limitation:

- Events are scheduled after transaction commit, preventing publication of rolled-back data. A broker outage after commit can still lose an event. A transactional outbox is the production-grade follow-up; this tradeoff is intentionally documented rather than hidden.

Next phase starting point:

- Create `services/market-data-service` using Java 21 and Spring Boot.
- Generate synthetic price ticks with bounded scheduling.
- Persist price history and publish `market.prices.v1` events.
- Add latest-price/history endpoints and calculation tests.

## Phase 3 — Market Data Service

Status: complete (live PostgreSQL/Kafka smoke test pending Docker socket access)

Delivered:

- Java 21 / Spring Boot market-data service.
- Manual price-ingestion endpoint plus latest-price and price-history APIs.
- JDBC persistence against shared securities and `market_prices` tables.
- Versioned `MARKET_PRICE_UPDATED` Kafka events published after transaction commit.
- Opt-in geometric-random-walk simulator with configurable drift, volatility, batch size, and interval.
- Paged iteration across the security universe with deterministic wraparound.
- Request validation, structured problem responses, health probes, and metrics configuration.

Verification:

- PASS: Maven compilation targeting Java 21.
- PASS: 3 simulator tests, 0 failures and 0 errors.
- PASS: stable price under zero drift and volatility.
- PASS: positive simulated prices and contract-aligned event fields.
- PASS: paged batches traverse all securities and wrap to the first page.
- PASS: test discovery/build works entirely from the local Maven dependency cache.
- PENDING: live JDBC, HTTP, and Kafka publication smoke tests because the execution sandbox cannot access Docker.

Known MVP limitations:

- Like the transaction service, Kafka publication is post-commit but does not yet use a durable outbox.
- The simulator is intentionally synthetic and is not calibrated to reproduce a specific real market distribution.

Next phase starting point:

- Create `services/analytics-service` using Python and FastAPI.
- Implement daily returns, annualized volatility, Sharpe ratio, and maximum drawdown.
- Add raw-history and pre-aggregated query paths suitable for later benchmarking.
- Add deterministic numerical tests before integrating the dashboard.

## Phase 4 — Analytics Service

Status: complete (live PostgreSQL query verification pending Docker socket access)

Delivered:

- Python 3.12+ / FastAPI analytics service.
- Dependency-free financial calculation core.
- Simple returns, annualized sample volatility, annualized Sharpe ratio, and maximum drawdown.
- Raw SQL path reconstructing daily cash and holdings from processed transactions and historical prices.
- Indexed aggregate path reading `portfolio_daily_values`.
- Refresh endpoint that upserts reconstructed values for later optimized reads.
- Configurable risk-free rate and annualization periods.
- Project-local dependency environment and packaging configuration.

Verification:

- PASS: 10 Python tests, 0 failures.
- PASS: known 20% cumulative-return and 10% drawdown case.
- PASS: zero volatility produces an undefined (`null`) Sharpe ratio.
- PASS: non-positive portfolio values are rejected.
- PASS: histories are chronologically sorted before calculation.
- PASS: API response, refresh, validation, and not-found behavior.
- PASS: raw query structurally depends on transactions and market prices.
- PASS: aggregated query reads only indexed daily values.
- PENDING: execute both SQL paths against live PostgreSQL because the sandbox cannot access Docker.

Metric definitions:

- Volatility uses sample standard deviation rather than population standard deviation.
- Maximum drawdown is represented as a positive loss fraction.
- Raw valuation currently produces calendar-day observations; callers can change `periods_per_year` from its default of 252.

Known MVP limitations:

- Historical valuation uses the latest available price at or before each date and does not model splits, dividends, fees, or taxes.
- Aggregate refresh is request-driven. Kafka-triggered refresh can be added after the core end-to-end path is working.

Next phase starting point:

- Create the React/TypeScript dashboard.
- Build portfolio summary, risk cards, value history, positions, and recent transactions views.
- Use a typed API client with configurable service URLs.
- Provide empty, loading, and partial-service-error states so the MVP remains demonstrable.

## Phase 5 — React Dashboard

Status: complete

Delivered:

- React 19 / TypeScript portfolio dashboard with responsive desktop, tablet, and mobile layouts.
- Net asset value, total P&L, Sharpe ratio, drawdown, volatility, and capital-exposure views.
- Portfolio history visualization, holdings table, and recent buy/sell activity.
- Typed parallel API client spanning transaction, market-data, and analytics services.
- Live, connecting, and explicit simulated-data states.
- Manual refresh and bounded request timeout behavior.
- Configurable service origins and portfolio ID through frontend environment variables.
- CORS configuration in all three backend services for local dashboard integration.
- Project-specific social preview asset aligned with the dashboard design.

Verification:

- PASS: production frontend build.
- PASS: 2 rendered-output/integration-structure tests.
- PASS: transaction-service regression suite (3 tests).
- PASS: market-data-service regression suite (3 tests).
- PASS: analytics-service regression suite (10 tests).
- PASS: server/client timestamp hydration mismatch found in preview and corrected.
- PASS: starter preview code, metadata marker, and unused loading-skeleton dependency removed.

Design decisions:

- The first viewport leads with portfolio value and risk rather than generic application navigation.
- If live services are unavailable, the UI remains functional but labels all fallback content as simulated.
- The dashboard uses dependency-free CSS data bars to keep the frontend small and make historical behavior visible without a charting framework.

Next phase starting point:

- Add production Dockerfiles for both Spring Boot services, FastAPI, and React.
- Add every application service to Docker Compose with internal service URLs and health dependencies.
- Build images and execute the first complete container-backed happy-path smoke test when Docker access is available.

## Phase 6 — Local Container Runtime

Status: complete

Delivered:

- Multi-stage, non-root Docker images for both Spring Boot services, FastAPI analytics, and the React/vinext dashboard.
- One Docker Compose topology for PostgreSQL, Kafka, Kafka topic initialization, Kafka UI, all application services, and the dashboard.
- Health probes, dependency ordering, restart policies, configurable host ports, and internal container-network service discovery.
- Deterministic demo portfolio and security seed data for a reproducible first run.
- End-to-end smoke script that submits/validates market data and a trade, refreshes analytics aggregates, and verifies the analytics response.
- Faster Java image builds after removing an overly broad Maven offline-resolution step.
- Explicit Spring constructor injection annotations discovered through real container startup.

Verification:

- PASS: all four application images build successfully.
- PASS: Java image builds execute both three-test Maven suites.
- PASS: frontend image executes a production vinext build.
- PASS: all seven long-running containers report healthy/running status.
- PASS: dashboard returns HTTP success from its mapped host port.
- PASS: end-to-end smoke script completes against the containerized APIs and PostgreSQL.
- PASS: Kafka offsets confirm one transaction event and continuing simulated market-price events.
- PASS: deterministic demo portfolio analytics contain at least one observation.

Local verification ports:

- Existing host services occupied `5432` and `3000`, so this verification run used PostgreSQL `5433` and dashboard `3002` through environment overrides. Container-internal ports and default configuration remain unchanged.

Known MVP limitations:

- Images favor readability and reliability over minimum image size.
- The frontend bundles browser-facing API origins at image build time and must be rebuilt when those origins change.
- Compose provides restart-based resilience on one Docker host; multi-replica behavior belongs to the Kubernetes phase.

Next phase starting point:

- Add Kubernetes Deployments, Services, ConfigMaps, Secrets, probes, and horizontal pod autoscaling.
- Keep PostgreSQL and Kafka local/demo oriented and document the resource assumptions.
- Validate rendered manifests locally before attempting a cluster-backed smoke test.

## Phase 7 — Kubernetes Packaging and Autoscaling

Status: complete (cluster-backed smoke test not available in the current environment)

Delivered:

- Kustomize base rendering a dedicated namespace and 20 Kubernetes resources.
- Deployments and ClusterIP Services for transaction, market-data, analytics, and dashboard workloads.
- StatefulSets, persistent-volume claims, services, and startup probes for PostgreSQL and single-node Kafka.
- Self-contained PostgreSQL initialization ConfigMap with schema and deterministic demo seed migrations.
- Retry-safe Kafka Job creating both six-partition event topics.
- Readiness and liveness probes plus CPU/memory requests and limits on all application workloads.
- Autoscaling/v2 HPAs for transaction, analytics, and dashboard workloads with bounded replica counts and scale-down stabilization.
- Dependency-wait init containers for the database- and Kafka-backed services.
- Local Kubernetes runbook, Make targets, and a repeatable offline validation script.

Verification:

- PASS: `kubectl kustomize infrastructure/kubernetes/base` renders successfully.
- PASS: 20 YAML documents parse successfully after rendering.
- PASS: validator confirms exactly four application Deployments and three HPAs.
- PASS: validator confirms every application Deployment has readiness/liveness probes and CPU/memory controls.
- PASS: Kubernetes migration copies exactly match the canonical database migrations.
- PASS: existing Docker Compose configuration remains valid.
- PENDING: apply to a real cluster and execute the port-forwarded smoke test; `kubectl` is installed, but no Kubernetes API server is configured in this environment.

Design decisions:

- The market-data simulator is fixed at one replica because horizontally scaling an in-process scheduler would emit duplicate ticks without leader election.
- PostgreSQL and Kafka remain single-node demo infrastructure. Stateless APIs carry the autoscaling demonstration.
- Cluster services stay private. Local `kubectl port-forward` preserves the browser-facing API origins already compiled into the dashboard.
- The Kubernetes Secret intentionally contains only documented demo credentials and must not be presented as production secret management.

Next phase starting point:

- Create a deterministic bulk-data generator for 10,000 securities and 1,000,000 transactions.
- Preserve generator parameters and timings as benchmark artifacts.
- Benchmark raw analytics queries against the indexed aggregate path and report measured results without preselecting the claimed improvement percentage.

## Phase 8 — Large Dataset and Query Benchmarking

Status: complete

Delivered:

- Set-based PostgreSQL generator defaulting to 10,000 deterministic securities and 1,000,000 deterministic processed transactions.
- Thirteen monthly price observations per generated security, current positions, and a reconciled benchmark-portfolio cash balance.
- Conflict-safe IDs and inserts so interrupted generation can be resumed without duplicate benchmark rows.
- Raw-versus-indexed-aggregate SQL harness using the same 30-day valuation structure as the analytics repository.
- Independent run counts appropriate for the expensive raw query and fast aggregate query.
- Mean, median, p95, and measured improvement output derived inside PostgreSQL.
- Timestamped report capture with dataset counts, host details, and Docker versions.
- Benchmarking runbook, Make targets, shell input validation, and five static asset tests.

Verification:

- PASS: 5 benchmark asset tests.
- PASS: generator and benchmark shell syntax checks.
- PASS: invalid zero-size generator input is rejected before database access.
- PASS: Docker Compose configuration remains valid.
- PASS: Kubernetes validation remains valid.
- PASS: 100-security/1,000-transaction database trial and one-run query-path trial.
- PASS: full generation produced exactly 10,000 benchmark securities, 1,000,000 transactions, and 130,000 prices.
- PASS: all 1,000,000 transactions touch all 10,000 generated securities and span 2025-01-01 through 2025-12-31.
- PASS: generated positions have no negative quantities; observed quantities range from 240 to 265 units.
- PASS: 30 aggregate rows were materialized and returned through the live analytics API.
- PASS: timestamped raw benchmark report preserved under `benchmarks/reports/`.

Measured result:

- Raw reconstruction: 3 runs, 26,813.207 ms mean, 26,743.600 ms median, 27,749.094 ms p95.
- Indexed aggregate: 50 runs, 0.024 ms mean, 0.005 ms median, 0.015 ms p95.
- Mean-latency improvement: approximately 99.99991% for this database-only synthetic workload.

Integrity rule:

- No benchmark percentage has been fabricated. The résumé's 38–42% range remains a target until a saved report measures the actual workload. If the measured result differs, the résumé wording must be revised or tied to a separately measured API-level workload.

Next phase starting point:

- Build the concurrent HTTP load harness and define the exact 700-concurrent-request workload.
- Record request count, error rate, latency percentiles, test duration, and local hardware.
- Reconcile every résumé number against preserved evidence and revise unsupported wording.
- Finish GitHub-facing setup, diagrams, commands, and project demonstration guidance.

## Phase 9 — Load Testing and Portfolio Handoff

Status: complete

Delivered:

- Dependency-free Node.js HTTP load harness with simultaneous-worker release, warmup requests, per-request timeouts, and configurable success threshold.
- Timestamped JSON reports containing workload, status/error distributions, throughput, latency percentiles, threshold result, and host details.
- Canonical 700-request/concurrency-700 analytics evidence run.
- Final README with measured results and clear synthetic/local qualification.
- Updated architecture diagram and operational boundaries.
- Load-testing documentation, five-minute demonstration guide, and evidence-mapped résumé recommendations.
- Explicit list of claims that the current evidence does not support.

Canonical load result:

- 700 requests at concurrency 700.
- 700 HTTP 200 responses and 0 failures (100% request success).
- 1,221.842 ms wall duration and 572.905 requests/second.
- 944.111 ms p50, 1,173.890 ms p95, 1,176.712 ms p99, and 1,177.800 ms maximum latency.
- Apple M3, eight logical CPUs, 16 GB memory, macOS arm64, local Docker runtime.

Final verification:

- PASS: canonical JSON load report schema and thresholds.
- PASS: post-load Docker status shows PostgreSQL, Kafka, all three APIs, and dashboard healthy; Kafka UI running.
- PASS: end-to-end smoke test after million-row generation.
- PASS: 3 transaction-service tests and 3 market-data simulator tests.
- PASS: 10 analytics-service tests.
- PASS: production frontend build and 2 rendered/integration tests.
- PASS: 5 benchmark asset tests.
- PASS: Kubernetes 20-resource structural validation and Docker Compose validation.

Résumé integrity decision:

- Replace “99.9% availability” with the measured 700/700 local request result.
- Do not imply the one million generated database rows all traversed Kafka.
- Describe Kubernetes as authored/validated packaging, not a live cluster deployment.
- Replace the unsupported 38–42% statement with the recorded query latencies and explicitly defined workload.

Project status:

- All nine planned phases are complete. Remaining work is optional enhancement rather than MVP completion.
