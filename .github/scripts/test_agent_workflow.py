"""Tests of deterministic workflow logic (no network or AI calls)."""
import json
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import agent_workflow as a
import verify_reports as v

class ScopeTests(unittest.TestCase):
    def test_app_and_test_are_separate(self):
        self.assertTrue(a.permitted_path("implementazione", "backend/src/main/java/X.java", "A"))
        self.assertTrue(a.permitted_path("correzione", "frontend/src/App.jsx", "M"))
        self.assertFalse(a.permitted_path("implementazione", "frontend/tests/App.test.jsx", "A"))
        self.assertFalse(a.permitted_path("correzione", "backend/src/test/X.java", "M"))
        self.assertTrue(a.permitted_path("test", "backend/src/test/X.java", "A"))
        self.assertTrue(a.permitted_path("test", "frontend/src/App.test.jsx", "M"))
        self.assertFalse(a.permitted_path("test", "frontend/src/App.jsx", "M"))
        self.assertFalse(a.permitted_path("test", "frontend/tests/App.test.jsx", "D"))

    def test_workflow_and_credentials_are_protected(self):
        for path in (".github/workflows/ci.yml", "AGENTS.md", "backend/pom.xml",
                     "frontend/package-lock.json", "docs/rad/C17_RequirementsAnalysisDocument_RAD.pdf",
                     "frontend/public/.env", "frontend/src/../../AGENTS.md",
                     "backend/src/main/private.pem", "frontend/src/AGENTS.md"):
            for phase in a.ROLE:
                self.assertFalse(a.permitted_path(phase, path, "M"), (phase, path))

    def test_ineed_ai_service_and_project_artifacts(self):
        for path in ("ai-service/app/main.py", "ai-service/src/matching.py"):
            self.assertTrue(a.permitted_path("implementazione", path, "A"))
            self.assertFalse(a.permitted_path("test", path, "M"))
        for path in ("ai-service/tests/test_matching.py", "ai-service/tests/pkg/test_api.py", "ai-service/tests/conftest.py"):
            self.assertTrue(a.permitted_path("test", path, "A"))
            self.assertFalse(a.permitted_path("implementazione", path, "M"))
            self.assertFalse(a.permitted_path("test", path, "D"))
        for path in ("docs/odd/DesignPattern.md", "docs/contratti/API.md", "docs/design-patterns/pattern.md",
                     "docs/test/TF.md", "docs/agentic-workflow-iterazioni.md",
                     "ai-service/pyproject.toml", "ai-service/app/requirements-dev.txt",
                     "ai-service/app/uv.lock", "ai-service/app/setup.py", "ai-service/tests/pytest.ini"):
            for phase in a.ROLE:
                self.assertFalse(a.permitted_path(phase, path, "M"), (phase, path))

    def test_python_tests_outside_canonical_directory_are_protected(self):
        for path in ("ai-service/app/test_matching.py", "ai-service/src/pkg/matching_test.py",
                     "ai-service/app/conftest.py", "ai-service/app/pkg/tests/helpers.py",
                     "ai-service/src/pkg/test/test_api.py", "ai-service/test/test_api.py",
                     "ai-service/src/test/test_api.py"):
            for status in ("A", "M", "D"):
                self.assertFalse(a.permitted_path("implementazione", path, status), path)
                self.assertFalse(a.permitted_path("correzione", path, status), path)
                self.assertFalse(a.permitted_path("test", path, status), path)
        for path in ("ai-service/app/matching.py", "ai-service/src/pkg/testimony.py",
                     "ai-service/app/config.py"):
            self.assertTrue(a.permitted_path("implementazione", path, "A"), path)
            self.assertFalse(a.permitted_path("test", path, "M"), path)

    def test_nested_infrastructure_and_build_configuration_is_protected(self):
        for path in ("backend/src/main/resources/application.yml",
                     "backend/src/main/resources/application-prod.properties",
                     "backend/src/test/resources/application-test.yaml",
                     "backend/src/main/resources/bootstrap.properties",
                     "backend/src/main/resources/logback-spring.xml",
                     "frontend/public/nginx.conf", "frontend/src/vite.config.js",
                     "frontend/tests/vitest.config.ts", "frontend/src/tsconfig.app.json",
                     "frontend/src/pnpm-lock.yaml", "ai-service/app/gunicorn.conf.py",
                     "ai-service/src/alembic.ini", "ai-service/tests/uvicorn.yaml",
                     "backend/src/main/build.gradle.kts", "frontend/src/sonar-project.properties"):
            for phase in a.ROLE:
                for status in ("A", "M", "D"):
                    self.assertFalse(a.permitted_path(phase, path, status), (phase, path, status))
        for path in ("backend/src/main/java/SecurityConfig.java",
                     "frontend/src/components/ConfigPanel.jsx", "ai-service/app/config.py"):
            self.assertTrue(a.permitted_path("implementazione", path, "M"), path)

    def test_non_regular_files_rejected(self):
        with patch.object(a, "git", side_effect=["A\0frontend/src/link.jsx\0", "120000 x"]):
            with self.assertRaises(ValueError):
                a.check_scope("implementazione")

    def test_linked_issue(self):
        self.assertEqual(a.linked_issue("Closes #44\nText"), 44)
        self.assertEqual(a.linked_issue("Refs #123"), 123)
        self.assertIsNone(a.linked_issue("No issue"))

    def test_issue_fingerprint_ignores_assignment_and_labels(self):
        issue = {"title": "A", "body": "B", "labels": ["x"]}
        other = dict(issue, labels=["y"], assignees=["z"])
        self.assertEqual(a.fingerprint(issue), a.fingerprint(other))
        self.assertNotEqual(a.fingerprint(issue), a.fingerprint(dict(issue, body="C")))

    def test_approval_legacy_and_new_marker(self):
        issue = {"number": 1, "title": "A", "body": "B", "assignees": [{"login": "tm"}]}
        plan = {"id": 1, "user": {"login": "github-actions[bot]"},
                "body": a.PLAN_HEADER + "\n<!-- ineed-plan: " + a.fingerprint(issue) + " -->"}
        with patch.object(a, "pages", return_value=[plan]):
            self.assertEqual(a.latest_plan(issue), plan)
            with self.assertRaises(ValueError):
                a.latest_plan(dict(issue, body="Changed"))
        old = dict(plan, body=a.PLAN_HEADER)
        with patch.object(a, "pages", return_value=[old]):
            self.assertEqual(a.latest_plan(issue), old)

    def test_planning_history_preserves_conversation(self):
        comments = [
            {"id": 1, "user": {"login": "github-actions[bot]"}, "body": a.PLAN_HEADER + "\nPiano 1"},
            {"id": 2, "user": {"login": "tm"}, "body": "Prima osservazione"},
            {"id": 3, "user": {"login": "github-actions[bot]"}, "body": a.PLAN_HEADER + "\nPiano 2"},
            {"id": 4, "user": {"login": "tm"}, "body": "AGENTE PIANO: ultima richiesta"},
        ]
        evidence = {"issue": {"body": "Obiettivo"}, "request": comments[-1]["body"]}
        a.planning_history(comments, evidence)
        self.assertEqual(evidence["previous_plan"], comments[2]["body"])
        self.assertEqual([c["id"] for c in evidence["issue_comments"]], [1, 2, 3, 4])
        self.assertNotIn("history_notice", evidence)

    def test_planning_history_prioritizes_recent_comments(self):
        comments = [
            {"id": 1, "user": {"login": "tm"}, "body": "x" * 4000},
            {"id": 2, "user": {"login": "github-actions[bot]"}, "body": a.PLAN_HEADER + "\nUltimo piano"},
            {"id": 3, "user": {"login": "tm"}, "body": "AGENTE PIANO: correzione"},
        ]
        evidence = {"request": comments[-1]["body"]}
        a.planning_history(comments, evidence, limit=1500)
        self.assertEqual(evidence["previous_plan"], comments[1]["body"])
        self.assertEqual([c["id"] for c in evidence["issue_comments"]], [2, 3])
        self.assertIn("history_notice", evidence)

    def test_ci_evidence_ignores_approval_only_run(self):
        blocked = {"id": 3, "event": "push", "status": "completed", "conclusion": "action_required"}
        green = {"id": 2, "event": "push", "status": "completed", "conclusion": "success"}
        red = {"id": 4, "event": "workflow_dispatch", "status": "completed", "conclusion": "failure"}
        active = {"id": 5, "event": "workflow_dispatch", "status": "in_progress", "conclusion": None}
        self.assertEqual(a.select_ci_run([blocked, green]), green)
        self.assertEqual(a.select_ci_run([red, blocked, green]), red)
        self.assertEqual(a.select_ci_run([active, green]), green)
        self.assertEqual(a.select_ci_run([active, blocked]), active)
        self.assertIsNone(a.select_ci_run([blocked]))

    def test_ci_selection_ignores_historical_extended_runs(self):
        extended = {"id": 6, "event": "workflow_dispatch", "display_title": "CI-EXTENDED / feature",
                    "status": "in_progress", "conclusion": None}
        extended_done = dict(extended, status="completed", conclusion="failure")
        ordinary = {"id": 7, "event": "workflow_dispatch", "display_title": "CI / feature",
                    "status": "completed", "conclusion": "success"}
        self.assertEqual(a.select_ci_run([extended, ordinary]), ordinary)
        self.assertEqual(a.select_ci_run([extended_done, ordinary]), ordinary)
        self.assertIsNone(a.select_ci_run([extended, extended_done]))
        workflow = Path(__file__).parents[1] / "workflows" / "ci.yml"
        workflow_text = workflow.read_text(encoding="utf-8")
        self.assertNotIn(a.EXTENDED_CI_TITLE_PREFIX, workflow_text)
        self.assertNotIn("run_extended_checks", workflow_text)
        self.assertNotIn("extended-integration:", workflow_text)
        self.assertIn("run-name: CI / ${{ github.ref_name }}", workflow_text)

    def test_ci_selection_excludes_final_review_even_with_matching_head(self):
        review = {"id": 9, "event": "pull_request_review", "display_title": "CI / 41/merge",
                  "status": "completed", "conclusion": "success", "head_sha": "b"*40, "head_branch": "branch"}
        ordinary = dict(review, id=8, event="workflow_dispatch", display_title="CI / branch", conclusion="failure")
        self.assertEqual(a.select_ci_run([review, ordinary]), ordinary)
        self.assertIsNone(a.select_ci_run([review]))
        self.assertIsNone(a.select_ci_run([dict(review, event=None)]))
        with patch.object(a, "repo_api", return_value={"workflow_runs": [review, ordinary]}):
            self.assertEqual(a.test_ci_run("b"*40, "branch"), ordinary)
            self.assertIsNone(a.test_ci_run("c"*40, "branch"))

    def test_sonar_scope_matches_canonical_tests_and_properties(self):
        root = Path(__file__).resolve().parents[2]
        properties = dict(line.split("=", 1) for line in (root / "sonar-project.properties").read_text().splitlines() if line.startswith("sonar."))
        workflow = (root / ".github/workflows/sonarqube.yml").read_text()
        for key, value in properties.items():
            if key != "sonar.sourceEncoding":
                self.assertIn(f"-D{key}={value}\n", workflow)
        self.assertIn("frontend/tests", properties["sonar.tests"].split(","))
        self.assertIn("ai-service/tests/**/*.py", properties["sonar.test.inclusions"].split(","))
        self.assertIn("frontend/tests/**/*", properties["sonar.test.inclusions"].split(","))

    def test_ci_summary_distinguishes_pr_head_and_verified_run_sha(self):
        workflow = Path(__file__).parents[1] / "workflows" / "ci.yml"
        workflow_text = workflow.read_text(encoding="utf-8")
        self.assertIn("PR_HEAD_SHA: ${{ github.event.pull_request.head.sha || github.sha }}", workflow_text)
        self.assertIn("RUN_SHA: ${{ github.sha }}", workflow_text)
        self.assertIn('"Commit: \\`$PR_HEAD_SHA\\` (PR head)"', workflow_text)
        self.assertIn('"SHA verificato dalla run: \\`$RUN_SHA\\`"', workflow_text)
        self.assertIn('== "$PR_HEAD_SHA"', workflow_text)

    def test_commit_traces_request_without_fake_coauthor(self):
        message = a.commit_message("test", "issue #55", "tm2",
                                   ["tm1", "tm2"], "https://github.com/run")
        self.assertIn("(tm2)", message)
        self.assertIn("Requested-by: tm2", message)
        self.assertIn("Task-assignees: tm1, tm2", message)
        self.assertEqual([line for line in message.splitlines() if line.startswith("Co-authored-by:")],
                         ["Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>"])

    def test_automatic_coauthors_credit_only_assigned_phase_initiator(self):
        users = [{"login": "tm", "id": 123, "type": "User"},
                 {"login": "other", "id": 456, "type": "User"}]
        for phase in ("implementazione", "test", "correzione"):
            with self.subTest(phase=phase):
                selected = a.automatic_coauthors(users, "TM")
                self.assertEqual(selected, [users[0]])
                message = a.commit_message(phase, "issue #55", "tm", ["tm", "other"], "url", selected)
                self.assertIn("Task-assignees: tm, other", message)
                self.assertNotIn("Coauthor-claim:", message)
                self.assertEqual(message.count("Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>"), 1)
                self.assertNotIn("Co-authored-by: other", message)
                self.assertTrue(message.endswith("Co-authored-by: tm <123+tm@users.noreply.github.com>"))

    def test_automatic_coauthors_reject_non_assignees_bots_and_invalid_ids(self):
        users = [{"login": "tm", "id": 123, "type": "User"},
                 {"login": "automation", "id": 456, "type": "Bot"},
                 {"login": "invalid", "id": 0, "type": "User"}]
        for actor in ("pm", "outsider", "automation", "invalid", "github-actions[bot]", None):
            self.assertEqual(a.automatic_coauthors(users, actor), [])
        self.assertEqual(a.automatic_coauthors([], "tm"), [])

    def test_apply_new_approved_plan(self):
        pr = {"number": 60, "body": "Closes #59\n<!-- ineed-approved-plan: 1 -->\nPiano approvato: https://github.com/old\n"}
        with patch.object(a, "repo_api") as api:
            a.apply_approved_plan(pr, {"id": 2, "html_url": "https://github.com/new"})
            body = api.call_args.args[2]["body"]
            self.assertIn("Closes #59", body)
            self.assertIn("ineed-approved-plan: 2", body)
            self.assertNotIn("ineed-approved-plan: 1", body)

    def test_pr_plan_preserves_approved_version(self):
        comments = [
            {"id": 1, "user": {"login": "github-actions[bot]"}, "body": a.PLAN_HEADER + " v1",
             "created_at": "2026-11-26T10:00:00Z"},
            {"id": 2, "user": {"login": "github-actions[bot]"}, "body": a.PLAN_HEADER + " v2",
             "created_at": "2026-11-26T11:00:00Z"},
        ]
        pr = {"body": "<!-- ineed-approved-plan: 1 -->", "created_at": "2026-11-26T10:30:00Z"}
        self.assertEqual(a.approved_pr_plan({}, pr, comments), comments[0]["body"])
        self.assertEqual(a.approved_pr_plan({}, dict(pr, body="Closes #55"), comments), comments[0]["body"])

    def test_publish_creates_assigned_pr_and_one_ci(self):
        issue = {"number": 58, "title": "Task tecnico", "body": "Requisiti",
                 "assignees": [{"login": "tm", "id": 123, "type": "User"}]}
        ctx = {"issue": issue, "pr": None, "plan": {"id": 42, "html_url": "https://github.com/plan"},
               "base": "a" * 40, "head": "a" * 40, "branch": "agent/issue-58-implementazione"}
        with tempfile.TemporaryDirectory() as tmp, patch.multiple(
                a, ARTIFACT=Path(tmp), PHASE="implementazione", ACTOR="tm",
                REPO="I-Need-C17/I-Need"):
            (Path(tmp) / "state.json").write_text(json.dumps(a.state_for(ctx)))
            (Path(tmp) / "report.md").write_text("Implementato")
            (Path(tmp) / "changes.patch").write_text("patch")
            def fake_git(*args):
                return "b" * 40 + "\n" if args[:2] == ("rev-parse", "HEAD") else ""
            with patch.dict(a.os.environ, {"GITHUB_RUN_ID": "123"}), \
                 patch.object(a, "context", return_value=ctx), \
                 patch.object(a, "pages", return_value=[]), \
                 patch.object(a, "checkout"), patch.object(a, "git", side_effect=fake_git) as git, \
                 patch.object(a, "check_scope", return_value=["frontend/src/App.jsx"]), \
                 patch.object(a, "repo_api", side_effect=[{"number": 59}, {}]) as api, \
                 patch.object(a, "dispatch_ci", return_value="CI avviata") as dispatch, \
                 patch.object(a, "comment") as comment:
                a.publish()
            self.assertEqual(api.call_args_list[0].args[:2], ("pulls", "POST"))
            self.assertIn("ineed-approved-plan: 42", api.call_args_list[0].args[2]["body"])
            self.assertEqual(api.call_args_list[1].args, ("issues/59/assignees", "POST", {"assignees": ["tm"]}))
            dispatch.assert_called_once_with(ctx["branch"])
            comment.assert_called_once_with(59, "CI avviata")
            messages = [x.args[2] for x in git.call_args_list if x.args[:2] == ("commit", "-m")]
            self.assertEqual(len(messages), 1)
            self.assertIn("Requested-by: tm", messages[0])
            self.assertIn("Co-authored-by: tm <123+tm@users.noreply.github.com>", messages[0])
            self.assertNotIn("Coauthor-claim:", messages[0])

    def test_no_changes_does_not_commit_or_dispatch(self):
        pr = {"number": 59, "assignees": [{"login": "tm"}]}
        ctx = {"issue": None, "pr": pr, "plan": None,
               "base": "a" * 40, "head": "b" * 40, "branch": "agent/issue-58-implementazione"}
        with tempfile.TemporaryDirectory() as tmp, patch.multiple(
                a, ARTIFACT=Path(tmp), PHASE="test", ACTOR="tm", REPO="I-Need-C17/I-Need"):
            (Path(tmp) / "state.json").write_text(json.dumps(a.state_for(ctx)))
            (Path(tmp) / "report.md").write_text("Test gia adeguati")
            (Path(tmp) / "changes.patch").write_text("")
            with patch.dict(a.os.environ, {"GITHUB_RUN_ID": "124"}), \
                 patch.object(a, "context", return_value=ctx), patch.object(a, "checkout"), \
                 patch.object(a, "git") as git, patch.object(a, "dispatch_ci") as dispatch, \
                 patch.object(a, "complete_testing") as complete:
                a.publish()
            git.assert_not_called()
            dispatch.assert_not_called()
            self.assertIn("Nessuna modifica proposta", complete.call_args.args[3])
            self.assertIn("Fase avviata da: @tm", complete.call_args.args[3])
            self.assertFalse(complete.call_args.args[4])

    def test_tester_reuses_current_ci_without_duplicate(self):
        run = {"id": 1, "html_url": "https://github.com/run", "status": "completed"}
        job = {"name": "repository-checks", "status": "completed", "conclusion": "success", "steps": []}
        with patch.object(a, "test_ci_run", return_value=run), \
             patch.object(a, "wait_for_test_ci", return_value=(run, None)), \
             patch.object(a, "dispatch_ci") as dispatch, \
             patch.object(a, "repo_api", return_value={"jobs": [job]}), \
             patch.object(a, "pages", return_value=[]):
            passed, message = a.testing_result(59, "b"*40, "branch", False)
        self.assertTrue(passed)
        dispatch.assert_not_called()
        self.assertIn("riutilizzata", message)
        self.assertIn("SUPERATA", message)

    def test_tester_executes_ci_once_and_reports_failure(self):
        run = {"id": 1, "html_url": "https://github.com/run", "status": "completed"}
        job = {"name": "repository-checks", "status": "completed", "conclusion": "failure",
               "steps": [{"name": "Build e test", "conclusion": "failure"}]}
        summary = {"user": {"login": "github-actions[bot]"}, "body":
                   "<!-- ineed-ci-summary -->\nCommit: `" + "b"*40 +
                   "` (PR head)\nSHA verificato dalla run: `" + "c"*40 +
                   "`\n- Backend: 1 superati, 1 falliti/errori, 0 saltati\n- AI service: Non disponibile\n- Analisi SonarQube: esito nel workflow SonarQube Cloud separato (se configurato)\n- Test backend falliti: Example.TF_01\n[CI](https://github.com/r/actions/runs/1)"}
        with patch.object(a, "dispatch_ci", return_value="CI avviata") as dispatch, \
             patch.object(a, "wait_for_test_ci", return_value=(run, None)), \
             patch.object(a, "repo_api", return_value={"jobs": [job]}), \
             patch.object(a, "pages", return_value=[summary]), \
             patch.object(a, "comment") as comment, \
             patch.object(a, "dispatch_revision"):
            with self.assertRaises(ValueError):
                a.complete_testing(59, "b"*40, "branch", "Test scritti", True)
        dispatch.assert_called_once_with("branch")
        body = comment.call_args.args[1]
        self.assertIn("NON SUPERATA", body)
        self.assertIn("1 falliti/errori", body)
        self.assertIn("Build e test", body)
        self.assertIn("### Risultati dei test (JUnit)", body)
        self.assertIn("### Altri controlli CI", body)
        self.assertIn("Example.TF_01", body)
        self.assertIn("- AI service: Non disponibile", body)
        self.assertIn("- Analisi SonarQube: esito nel workflow SonarQube Cloud separato (se configurato)", body)

    def test_tester_rejects_outdated_commit(self):
        with patch.object(a, "repo_api", return_value={"state": "open", "head": {"sha": "c"*40}}):
            result, problem = a.wait_for_test_ci(59, "b"*40, "branch")
        self.assertIsNone(result)
        self.assertIn("commit cambiato", problem)

    def test_revision_dispatch_only_on_ready_current_commit(self):
        pr = {"state": "open", "draft": True, "head": {"sha": "b"*40}}
        with patch.object(a, "repo_api", return_value=pr), patch.object(a, "cmd") as call:
            a.dispatch_revision(59, "b"*40)
            call.assert_not_called()
            pr["draft"] = False
            a.dispatch_revision(59, "c"*40)
            call.assert_not_called()
            a.dispatch_revision(59, "b"*40)
            self.assertIn("revisione.yml", call.call_args.args)
            self.assertIn("pr_number=59", call.call_args.args)

    def test_ci_dispatch(self):
        with patch.object(a, "cmd", return_value="") as call:
            self.assertIn("CI avviata", a.dispatch_ci("agent/issue-1-implementazione"))
            call.assert_called_once_with("gh", "workflow", "run", "ci.yml", "--repo", a.REPO,
                                         "--ref", "agent/issue-1-implementazione")

    def test_ordinary_documentation_allowed(self):
        self.assertTrue(a.permitted_path("implementazione", "docs/guida.md", "A"))
        self.assertFalse(a.permitted_path("correzione", "docs/rad/uc/UC.md", "M"))

    def test_report_summary_survives_failed_and_missing_tests(self):
        with tempfile.TemporaryDirectory() as tmp:
            original = os.getcwd()
            try:
                os.chdir(tmp)
                Path("backend/target/surefire-reports").mkdir(parents=True)
                Path("backend/target/surefire-reports/TEST-Failure.xml").write_text(
                    '<testsuite><testcase><failure/></testcase><testcase/></testsuite>')
                with patch.dict(os.environ, {"GITHUB_STEP_SUMMARY": str(Path(tmp) / "summary"),
                                             "GITHUB_OUTPUT": str(Path(tmp) / "output")}), \
                     patch.object(v.sys, "argv", ["verify_reports.py", "--summary"]):
                    self.assertEqual(v.main(), 1)
                report = Path("summary").read_text()
                self.assertIn("| Backend | 1 | 1 | 0 |", report)
                self.assertIn("| Frontend | N/D | N/D | N/D |", report)
                self.assertIn("backend=1 superati, 1 falliti/errori, 0 saltati", Path("output").read_text())
            finally:
                os.chdir(original)

    def test_initial_structural_summary_does_not_claim_application_tests(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for directory in ("backend", "frontend", "ai-service"):
                (root / directory).mkdir()
                (root / directory / ".gitkeep").touch()
            (root / "ai-service" / "app").mkdir()
            (root / "ai-service" / "app" / "main.py").touch()
            summary = v.structural_status(root)
            self.assertEqual(summary["backend"], "N/A (componente non inizializzato)")
            self.assertEqual(summary["frontend"], "N/A (componente non inizializzato)")
            self.assertEqual(summary["ai_service"], "Non eseguito (CI applicativa da configurare)")

    def test_failed_test_names_are_reported_without_assertion_details(self):
        with tempfile.TemporaryDirectory() as tmp:
            report = Path(tmp) / "test.xml"
            report.write_text('<testsuite><testcase classname="Example" name="TF_01"><failure>secret assertion</failure></testcase><testcase name="TF_02"/><testcase classname="App" name="TF_03"><error/></testcase></testsuite>')
            names = v.failed_test_names([report])
            self.assertEqual(names, "Example.TF_01; App.TF_03")
            self.assertNotIn("secret assertion", names)

    def test_reports_count_skipped_and_failure(self):
        with tempfile.TemporaryDirectory() as tmp:
            p = Path(tmp) / "report.xml"
            p.write_text('<testsuite><testcase classname="DatabaseIntegrationTest"><skipped/></testcase><testcase/><testcase><failure/></testcase></testsuite>')
            self.assertEqual(v.count_reports([p]), (2, 1, 1, True))

if __name__ == "__main__":
    unittest.main()
