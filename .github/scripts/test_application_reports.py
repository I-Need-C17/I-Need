"""Tests of the JUnit report parser for the three components (no network or AI calls)."""
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import verify_reports as v

PASSING = '<testsuite><testcase classname="x.Ok" name="a"/><testcase classname="x.Ok" name="b"/></testsuite>'
AI_MIXED = ('<testsuite>'
            '<testcase classname="tests.test_api" name="test_ok"/>'
            '<testcase classname="tests.test_api" name="test_skip"><skipped/></testcase>'
            '<testcase classname="tests.test_api" name="test_ko"><failure>secret assertion</failure></testcase>'
            '</testsuite>')
DB_PASSED = '<testsuite><testcase classname="it.unisa.ineed.DatabaseIntegrationTest" name="connects"/></testsuite>'
DB_SKIPPED = '<testsuite><testcase classname="it.unisa.ineed.DatabaseIntegrationTest" name="connects"><skipped/></testcase></testsuite>'


def write(root, relative, text):
    path = Path(root) / relative
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


def run_summary(root, env=None):
    """Run verify_reports.main(--summary) reading reports from root; return (exit code, outputs, summary)."""
    out, summ = Path(root) / "github_output", Path(root) / "github_summary"
    environment = {"INEED_REPORTS_DIR": str(root), "GITHUB_OUTPUT": str(out), "GITHUB_STEP_SUMMARY": str(summ)}
    environment.update(env or {})
    with patch.dict(os.environ, environment), patch.object(v.sys, "argv", ["verify_reports.py", "--summary"]):
        code = v.main()
    lines = out.read_text().splitlines() if out.exists() else []
    outputs = dict(line.split("=", 1) for line in lines)
    return code, outputs, summ.read_text() if summ.exists() else ""


def write_all(root, ai=AI_MIXED, backend=PASSING, frontend=PASSING):
    if backend is not None:
        write(root, "backend/target/surefire-reports/TEST-Backend.xml", backend)
    if frontend is not None:
        write(root, "frontend/test-results/junit.xml", frontend)
    if ai is not None:
        write(root, "ai-service/test-results/junit.xml", ai)


class ApplicationReportTests(unittest.TestCase):
    def test_ai_service_is_counted_with_normalized_key(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp)
            code, outputs, summary = run_summary(tmp)
        self.assertEqual(code, 1)  # c'e' un test fallito
        self.assertEqual(outputs["ai_service"], "1 superati, 1 falliti/errori, 1 saltati")
        self.assertEqual(outputs["ai_service_failed"], "tests.test_api.test_ko")
        self.assertNotIn("ai service", outputs)
        self.assertIn("| AI service | 1 | 1 | 1 |", summary)
        self.assertIn("Test falliti ai-service: tests.test_api.test_ko", summary)
        self.assertNotIn("secret assertion", summary)

    def test_all_components_passing_returns_success(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING)
            code, outputs, _ = run_summary(tmp)
        self.assertEqual(code, 0)
        for key in ("backend", "frontend", "ai_service"):
            self.assertEqual(outputs[key], "2 superati, 0 falliti/errori, 0 saltati")
            self.assertEqual(outputs[key + "_failed"], "")
        self.assertEqual(outputs["postgresql"], "non eseguito")

    def test_missing_ai_report_fails_and_is_declared(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=None)
            code, outputs, summary = run_summary(tmp)
        self.assertEqual(code, 1)
        self.assertEqual(outputs["ai_service"], "Non disponibile")
        self.assertIn("| AI service | N/D | N/D | N/D |", summary)

    def test_invalid_or_empty_report_fails(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai="<testsuite><broken")
            code, outputs, _ = run_summary(tmp)
        self.assertEqual(code, 1)
        self.assertEqual(outputs["ai_service"], "Non disponibile")
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai="<testsuite/>")
            code, _, _ = run_summary(tmp)
        self.assertEqual(code, 1)  # nessun test eseguito

    def test_all_skipped_is_not_a_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai='<testsuite><testcase name="a"><skipped/></testcase></testsuite>')
            code, outputs, _ = run_summary(tmp)
        self.assertEqual(code, 1)
        self.assertEqual(outputs["ai_service"], "0 superati, 0 falliti/errori, 1 saltati")

    def test_postgresql_integration_test_must_run_when_enabled(self):
        enabled = {"INEED_DB_TESTS": "true"}
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING, backend=DB_PASSED)
            code, outputs, _ = run_summary(tmp, enabled)
        self.assertEqual((code, outputs["postgresql"]), (0, "success"))
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING, backend=DB_SKIPPED + "")
            write(tmp, "backend/target/surefire-reports/TEST-Other.xml", PASSING)
            code, outputs, _ = run_summary(tmp, enabled)
        self.assertEqual((code, outputs["postgresql"]), (1, "failure"))
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING, backend=PASSING)  # il test DB non compare nei report
            code, outputs, _ = run_summary(tmp, enabled)
        self.assertEqual((code, outputs["postgresql"]), (1, "failure"))

    def test_postgresql_not_claimed_when_not_enabled_or_backend_missing(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING, backend=DB_PASSED)
            _, outputs, _ = run_summary(tmp, {"INEED_DB_TESTS": "false"})
        self.assertEqual(outputs["postgresql"], "non eseguito")
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING, backend=None)
            code, outputs, _ = run_summary(tmp, {"INEED_DB_TESTS": "true"})
        self.assertEqual((code, outputs["postgresql"], outputs["backend"]), (1, "non eseguito", "Non disponibile"))

    def test_failsafe_reports_are_included(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING)
            write(tmp, "backend/target/failsafe-reports/TEST-It.xml", PASSING)
            _, outputs, _ = run_summary(tmp)
        self.assertEqual(outputs["backend"], "4 superati, 0 falliti/errori, 0 saltati")

    def test_failed_names_are_ascii_single_line_and_bounded(self):
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "r.xml"
            cases = "".join(f'<testcase classname="C{i}" name="t&#10;{i}\u00e8"><failure/></testcase>' for i in range(12))
            report.write_text(f"<testsuite>{cases}</testsuite>", encoding="utf-8")
            names = v.failed_test_names([report])
        self.assertNotIn("\n", names)
        self.assertTrue(names.isascii())
        self.assertTrue(names.endswith("altri 2 (vedi log)"))
        self.assertLess(len(names), 1900)

    def test_oversized_report_is_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "big.xml"
            report.write_text(PASSING)
            with patch.object(v, "MAX_REPORT_BYTES", 10):
                with self.assertRaises(OSError):
                    v.count_reports([report])

    def test_default_reports_dir_is_current_directory(self):
        with tempfile.TemporaryDirectory() as tmp:
            write_all(tmp, ai=PASSING)
            original = os.getcwd()
            try:
                os.chdir(tmp)
                env = {k: v_ for k, v_ in os.environ.items() if k != "INEED_REPORTS_DIR"}
                with patch.dict(os.environ, env, clear=True), \
                     patch.object(v.sys, "argv", ["verify_reports.py", "--summary"]):
                    self.assertEqual(v.main(), 0)
            finally:
                os.chdir(original)


if __name__ == "__main__":
    unittest.main()
