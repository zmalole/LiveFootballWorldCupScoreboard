#!/usr/bin/env python3
"""Tests for atdd_guard.py. Run: python3 .claude/hooks/test_atdd_guard.py"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOK = Path(__file__).with_name("atdd_guard.py")
SOURCE = "src/main/java/Scoreboard.java"


class AtddGuardTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.project = Path(temp.name).resolve()

    # --- Helpers ---

    def feature(self, time=1000):
        path = self.project / "src/test/resources/features/start.feature"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text("Feature: Start\n")
        os.utime(path, (time, time))
        os.utime(path.parent, (time, time))

    def raw_report(self, text, time=2000):
        path = self.project / "target/cucumber-report.json"
        path.parent.mkdir(exist_ok=True)
        path.write_text(text)
        os.utime(path, (time, time))

    def report(self, *scenarios, time=2000):
        """Each scenario is a list of step statuses."""
        elements = [{"type": "scenario", "steps": [
            {"result": {"status": s}} for s in steps]} for steps in scenarios]
        self.raw_report(json.dumps([{"elements": elements}]), time)

    def run_hook(self, tool, **tool_input):
        result = subprocess.run(
            [sys.executable, str(HOOK)], capture_output=True, text=True,
            env={**os.environ, "CLAUDE_PROJECT_DIR": str(self.project)},
            input=json.dumps({"hook_event_name": "PreToolUse", "tool_name": tool,
                              "cwd": str(self.project), "tool_input": tool_input}))
        self.assertEqual((0, ""), (result.returncode, result.stderr))
        if not result.stdout:
            return None, ""
        output = json.loads(result.stdout)["hookSpecificOutput"]
        self.assertEqual("PreToolUse", output["hookEventName"])
        return output["permissionDecision"], output["permissionDecisionReason"]

    def write(self, path=SOURCE):
        return self.run_hook("Write", file_path=str(self.project / path), content="x")

    def assert_denied(self, result, text):
        self.assertEqual("deny", result[0])
        self.assertIn(text, result[1])

    # --- State of the scenarios ---

    def test_denies_without_a_feature_file(self):
        self.assert_denied(self.write(), "No acceptance scenario")

    def test_denies_when_scenarios_have_not_been_run(self):
        self.feature()
        self.assert_denied(self.write(), "mvn test")

    def test_denies_when_the_report_is_older_than_a_feature_file(self):
        self.feature(time=3000)
        self.report(["failed"])
        self.assert_denied(self.write(), "mvn test")

    def test_denies_when_a_feature_was_deleted_after_the_run(self):
        self.feature()
        self.report(["failed"])
        folder = self.project / "src/test/resources/features"
        os.utime(folder, (3000, 3000))
        self.assert_denied(self.write(), "mvn test")

    def test_denies_when_the_report_is_unreadable_or_empty(self):
        self.feature()
        for text in ("", "{", "[]", "{}", "[1]", '[{"elements": []}]'):
            with self.subTest(text):
                self.raw_report(text)
                self.assert_denied(self.write(), "mvn test")

    def test_has_no_opinion_when_a_scenario_is_not_passing(self):
        self.feature()
        for status in ("failed", "pending", "undefined"):
            with self.subTest(status):
                self.report(["passed"], ["passed", status, "skipped"])
                self.assertEqual((None, ""), self.write())

    def test_recognises_a_failure_in_the_background(self):
        self.feature()
        self.raw_report(json.dumps([{"elements": [
            {"type": "background", "steps": [{"result": {"status": "undefined"}}]},
            {"type": "scenario", "steps": [{"result": {"status": "skipped"}}]}]}]))
        self.assertEqual((None, ""), self.write())

    def test_asks_when_every_scenario_passes(self):
        self.feature()
        self.report(["passed", "passed"], ["passed"])
        decision, reason = self.write()
        self.assertEqual("ask", decision)
        self.assertIn("refactoring", reason)

    def test_denies_when_steps_are_only_ambiguous_or_skipped(self):
        self.feature()
        for status in ("ambiguous", "skipped"):
            with self.subTest(status):
                self.report(["passed", status])
                self.assert_denied(self.write(), "step definitions")

    # --- Guarded targets ---

    def test_ignores_files_outside_production_code(self):
        for path in ("src/test/java/Steps.java", "pom.xml", "docs/src/main.md",
                     "src/main/../test/A.java"):
            with self.subTest(path):
                self.assertEqual((None, ""), self.write(path))

    def test_guards_edits_relative_paths_and_resources(self):
        self.assertEqual("deny", self.run_hook("Edit", file_path=SOURCE)[0])
        self.assertEqual("deny", self.write("src/test/../main/java/A.java")[0])
        self.assertEqual("deny", self.write("src/main/resources/a.txt")[0])

    # --- Shell commands ---

    def test_guards_shell_commands_that_write(self):
        for command in (f"cat > {SOURCE} <<'EOF'\nclass A {{}}\nEOF",
                        f'echo x >> "{SOURCE}"', f"echo x | tee {SOURCE}",
                        f"sed -i '' 's/a/b/' {SOURCE}", f"sed -Ei.bak s/a/b/ {SOURCE}",
                        f"perl -pi -e 's/a/b/' {SOURCE}", f"cp /tmp/A.java {SOURCE}",
                        f"cd /tmp && mv A.java {SOURCE}",
                        f"echo x 2>/dev/null >{SOURCE}"):
            with self.subTest(command):
                self.assertEqual("deny", self.run_hook("Bash", command=command)[0])

    def test_ignores_shell_commands_that_do_not_write_production_code(self):
        for command in (f"cat {SOURCE}", "ls src/main 2>/dev/null",
                        "grep -rn x src/main 2>&1 | head", "ls src/main &>/dev/null",
                        "grep -rn -- '->' src/main", "sed -n 1,5p " + SOURCE,
                        "echo x > notes.txt", "mvn test", "mkdir -p src/main/java"):
            with self.subTest(command):
                self.assertEqual((None, ""), self.run_hook("Bash", command=command))

    # --- Errors ---

    def test_denies_when_the_check_itself_fails(self):
        self.feature()
        (self.project / "target/cucumber-report.json").mkdir(parents=True)
        self.assertEqual("deny", self.write()[0])


if __name__ == "__main__":
    unittest.main()
