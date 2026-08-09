from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[1]
GENERATOR = (ROOT / "benchmarks/sql/generate_dataset.sql").read_text()
BENCHMARK = (ROOT / "benchmarks/sql/benchmark_queries.sql").read_text()


class BenchmarkAssetTests(unittest.TestCase):
    def test_resume_scale_defaults_are_present(self) -> None:
        self.assertIn("\\set security_count 10000", GENERATOR)
        self.assertIn("\\set transaction_count 1000000", GENERATOR)

    def test_ids_are_deterministic_and_inserts_are_restart_safe(self) -> None:
        self.assertIn("md5('benchmark-security-'", GENERATOR)
        self.assertIn("md5('benchmark-transaction-'", GENERATOR)
        self.assertGreaterEqual(GENERATOR.count("ON CONFLICT"), 4)

    def test_generator_reconciles_derived_portfolio_state(self) -> None:
        self.assertIn("INSERT INTO positions", GENERATOR)
        self.assertIn("cash_balance = p.initial_cash + cash.cash_delta", GENERATOR)
        self.assertIn("ANALYZE transactions", GENERATOR)

    def test_benchmark_executes_both_query_paths(self) -> None:
        self.assertIn("daily_positions AS", BENCHMARK)
        self.assertIn("FROM portfolio_daily_values", BENCHMARK)
        self.assertIn("percentile_cont(0.95)", BENCHMARK)

    def test_benchmark_reports_measured_improvement(self) -> None:
        self.assertIn("measured_improvement_percent", BENCHMARK)
        self.assertNotIn("38.0", BENCHMARK)
        self.assertNotIn("42.0", BENCHMARK)


if __name__ == "__main__":
    unittest.main()

