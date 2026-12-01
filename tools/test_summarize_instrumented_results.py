"""Regression tests for the instrumented-results summary used by CI."""

import os
import subprocess
import sys
import tempfile
import textwrap
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parents[1]
SCRIPT = REPO / "tools" / "summarize_instrumented_results.py"


class SummarizeInstrumentedResultsTest(unittest.TestCase):
    def run_script(self, root: Path):
        summary = root / "summary.md"
        summary.write_text("", encoding="utf-8")
        env = dict(os.environ, GITHUB_STEP_SUMMARY=str(summary))
        result = subprocess.run(
            [sys.executable, str(SCRIPT), str(root)],
            capture_output=True,
            text=True,
            env=env,
        )
        return result, summary.read_text(encoding="utf-8")

    def test_aggregates_every_xml_not_only_the_first(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for name, tests, failures, errors in (
                ("first", 4, 0, 0),
                ("second", 3, 1, 0),
                ("third", 5, 0, 2),
            ):
                path = root / "results" / name / f"TEST-{name}.xml"
                path.parent.mkdir(parents=True)
                path.write_text(
                    f'<testsuite name="{name}" tests="{tests}" failures="{failures}" '
                    f'errors="{errors}" skipped="0" time="1.0"></testsuite>',
                    encoding="utf-8",
                )
            result, summary = self.run_script(root)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("3 suites", summary)
            self.assertIn("12 tests", summary)
            self.assertIn("1 failed", summary)
            self.assertIn("2 errored", summary)
            self.assertIn("advisory", summary)

    def test_pass_line_is_written_to_the_step_summary(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            path = root / "TEST-all.xml"
            path.write_text(
                '<testsuite name="all" tests="7" failures="0" errors="0" skipped="0"></testsuite>',
                encoding="utf-8",
            )
            result, summary = self.run_script(root)
            self.assertEqual(0, result.returncode, result.stderr)
            self.assertIn("PASSED", summary)
            self.assertIn("7 tests", summary)

    def test_no_results_exits_nonzero_and_does_not_claim_a_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            result, summary = self.run_script(Path(tmp))
            self.assertNotEqual(0, result.returncode)
            self.assertIn("DID NOT RUN", summary)
            self.assertNotIn("PASSED", summary)


if __name__ == "__main__":
    unittest.main()
