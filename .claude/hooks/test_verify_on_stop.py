#!/usr/bin/env python3
"""Tests for verify_on_stop.py. Run: python3 .claude/hooks/test_verify_on_stop.py"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOK = Path(__file__).with_name("verify_on_stop.py")
SOURCE = "src/main/java/Scoreboard.java"
FEATURE = "src/test/resources/features/start.feature"
RED = 'echo "[INFO] noise"; echo "[ERROR] Scenario failed"; exit 1'


class VerifyOnStopTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.project = self.root / "project"
        self.bin = self.root / "bin"
        self.calls = self.root / "calls"
        self.bin.mkdir()
        self.write("pom.xml")
        self.write(SOURCE)
        self.maven("")

    # --- Helpers ---

    def write(self, path, text="x"):
        file = self.project / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text)

    def maven(self, script):
        """Put a fake mvn on the PATH that records its call and runs the script."""
        path = self.bin / "mvn"
        path.write_text(f'#!/bin/sh\necho "$PWD: $@" >> "{self.calls}"\n{script}\n')
        path.chmod(0o755)

    def maven_reports(self, *statuses):
        """The fake mvn succeeds and writes a Cucumber report."""
        steps = [{"result": {"status": s}} for s in statuses]
        report = json.dumps([{"elements": [{"steps": steps}]}])
        self.maven(f"mkdir -p target; echo '{report}' > target/cucumber-report.json")

    def runs(self):
        return len(self.calls.read_text().splitlines()) if self.calls.exists() else 0

    def execute(self, command, stdin):
        return subprocess.run(
            command, capture_output=True, text=True, input=stdin,
            env={**os.environ, "CLAUDE_PROJECT_DIR": str(self.project),
                 "PATH": f"{self.bin}:/usr/bin:/bin"})

    def stop(self, prompt="p1", active=False, command=(sys.executable, str(HOOK))):
        """Run the hook as Claude stops. Return its JSON output, or None if silent."""
        pending = {"prompt": "Hi", "prompt_id": prompt, "started": 0}
        self.write(".claude/hooks/.state/s.json", json.dumps(pending))
        log = self.project / "AI.md"
        log.unlink(missing_ok=True)
        data = {"hook_event_name": "Stop", "session_id": "s", "stop_hook_active": active}
        if prompt:
            data["prompt_id"] = prompt
        result = self.execute(command, json.dumps(data))
        self.assertEqual((0, ""), (result.returncode, result.stderr))
        output = json.loads(result.stdout) if result.stdout else None
        blocked = bool(output) and output.get("decision") == "block"
        self.assertEqual(not blocked, log.exists(), "logged exactly when Claude may finish")
        return output

    def assert_blocked(self, output, text="Scenario failed"):
        self.assertEqual("block", (output or {}).get("decision"))
        self.assertIn(text, output["reason"])

    def assert_warned(self, output, text="red"):
        self.assertEqual(["systemMessage"], list(output or {}))
        self.assertIn(text, output["systemMessage"])

    # --- When Maven runs ---

    def test_runs_verify_in_the_project(self):
        self.assertIsNone(self.stop())
        self.assertEqual(f"{self.project}: -B verify\n", self.calls.read_text())

    def test_does_not_run_again_without_a_change(self):
        self.stop()
        self.write("README.md")
        self.write("src/.DS_Store")
        self.assertIsNone(self.stop("p2"))
        self.assertEqual(1, self.runs())

    def test_runs_again_after_each_kind_of_change(self):
        self.stop()
        changes = {
            "changed": lambda: self.write(SOURCE, "y"),
            "added": lambda: self.write(FEATURE),
            "renamed": lambda: (self.project / FEATURE).rename(
                self.project / "src/test/resources/features/other.feature"),
            "deleted": lambda: (self.project / SOURCE).unlink(),
            "pom": lambda: self.write("pom.xml", "y"),
        }
        for number, (name, change) in enumerate(changes.items(), start=2):
            with self.subTest(name):
                change()
                self.assertIsNone(self.stop())
                self.assertEqual(number, self.runs())

    # --- Red results ---

    def test_sends_claude_back_with_the_errors(self):
        self.maven(RED)
        output = self.stop()
        self.assert_blocked(output)
        self.assertNotIn("noise", output["reason"])

    def test_warns_when_still_red_without_a_change(self):
        self.maven(RED)
        self.stop()
        self.assert_warned(self.stop(active=True))
        self.assertEqual(1, self.runs())

    def test_warns_when_still_red_after_a_change(self):
        self.maven(RED)
        self.stop()
        self.write(SOURCE, "y")
        self.assert_warned(self.stop(active=True))
        self.assertEqual(2, self.runs())

    def test_is_silent_when_fixed_after_being_sent_back(self):
        self.maven(RED)
        self.stop()
        self.maven("")
        self.write(SOURCE, "y")
        self.assertIsNone(self.stop(active=True))

    def test_is_silent_for_a_new_prompt_without_a_change(self):
        self.maven(RED)
        self.stop()
        self.stop(active=True)
        self.assertIsNone(self.stop("p2"))

    def test_sends_claude_back_again_for_a_new_prompt_with_a_change(self):
        self.maven(RED)
        self.stop()
        self.write(SOURCE, "y")
        self.assert_blocked(self.stop("p2"))

    def test_another_stop_hook_does_not_use_up_the_send_back(self):
        self.maven(RED)
        self.assert_blocked(self.stop(active=True))

    def test_without_a_prompt_id_relies_on_stop_hook_active(self):
        self.maven(RED)
        self.assert_blocked(self.stop(None))
        self.assert_warned(self.stop(None, active=True))

    # --- Steps that Maven tolerates ---

    def test_steps_that_did_not_pass_are_red(self):
        self.write(FEATURE)
        for status in ("pending", "undefined", "skipped"):
            with self.subTest(status):
                self.write(SOURCE, status)
                self.maven_reports("passed", status)
                self.assert_blocked(self.stop(status), status)

    def test_passed_steps_are_green(self):
        self.write(FEATURE)
        self.maven_reports("passed")
        self.assertIsNone(self.stop())

    def test_ignores_an_old_report_without_feature_files(self):
        self.write("target/cucumber-report.json",
                   '[{"elements": [{"steps": [{"result": {"status": "undefined"}}]}]}]')
        self.assertIsNone(self.stop())

    def test_removes_built_copies_of_feature_files(self):
        """Maven keeps the copy of a deleted feature file and would still run it."""
        self.write("target/test-classes/features/deleted.feature")
        self.stop()
        self.assertFalse((self.project / "target/test-classes/features").exists())

    # --- Maven or the hook does not work ---

    def test_warns_about_a_missing_maven_and_tries_again(self):
        (self.bin / "mvn").unlink()
        self.assert_warned(self.stop(), "not on the PATH")
        self.maven("")
        self.assertIsNone(self.stop())
        self.assertEqual(1, self.runs())

    def test_warns_about_a_timeout_and_tries_again(self):
        self.maven("exec sleep 5")
        code = (f"import sys; sys.path.insert(0, {str(HOOK.parent)!r}); "
                "import verify_on_stop as hook; hook.TIMEOUT = 0.5; hook.main()")
        self.assert_warned(self.stop(command=(sys.executable, "-c", code)), "longer than")
        self.maven("")
        self.assertIsNone(self.stop())
        self.assertEqual(2, self.runs())

    def test_warns_when_the_hook_fails(self):
        (self.project / ".claude/hooks/.state/verify.json").mkdir(parents=True)
        self.assert_warned(self.stop(), "verify_on_stop.py failed")

    def test_ignores_an_unreadable_state(self):
        for text in ("", "{", "[]"):
            with self.subTest(text):
                self.write(".claude/hooks/.state/verify.json", text)
                self.assertIsNone(self.stop())


if __name__ == "__main__":
    unittest.main()
