from portfolio_analytics.repository import AGGREGATED_HISTORY_SQL, RAW_HISTORY_SQL


def test_raw_path_reconstructs_from_transactions_and_prices() -> None:
    normalized = RAW_HISTORY_SQL.lower()
    assert "transactions" in normalized
    assert "market_prices" in normalized
    assert "generate_series" in normalized
    assert "lateral" in normalized


def test_aggregated_path_reads_only_daily_values() -> None:
    normalized = AGGREGATED_HISTORY_SQL.lower()
    assert "portfolio_daily_values" in normalized
    assert "transactions" not in normalized
    assert "market_prices" not in normalized

