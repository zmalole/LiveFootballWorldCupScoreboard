#!/usr/bin/env python3
"""Tests for format_java.py. Run: python3 .claude/hooks/test_format_java.py"""
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HOOK = Path(__file__).with_name("format_java.py")
SOURCE = "src/main/java/Scoreboard.java"


class FormatJavaTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.project = self.root / "project"
        self.bin = self.root / "bin"
        self.calls = self.root / "calls"
        self.bin.mkdir()
        self.maven("")

    # --- Helpers ---

    def maven(self, script):
        """Put a fake mvn on the PATH that records its call and runs the script."""
        path = self.bin / "mvn"
        path.write_text(f'#!/bin/sh\necho "$PWD: $@" >> "{self.calls}"\n{script}\n')
        path.chmod(0o755)

    def edit(self, path=SOURCE):
        """Run the hook as if Claude had just written the file."""
        file = self.project / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text("class Scoreboard {\n}\n")
        return subprocess.run(
            [sys.executable, str(HOOK)], capture_output=True, text=True,
            env={**os.environ, "CLAUDE_PROJECT_DIR": str(self.project),
                 "PATH": f"{self.bin}:/usr/bin:/bin"},
            input=json.dumps({"hook_event_name": "PostToolUse", "tool_name": "Write",
                              "cwd": str(self.project),
                              "tool_input": {"file_path": str(file)}}))

    def assert_silent(self, result):
        self.assertEqual((0, "", ""), (result.returncode, result.stdout, result.stderr))

    # --- Which files start Maven ---

    def test_ignores_other_file_types(self):
        self.assert_silent(self.edit("src/test/resources/features/start.feature"))
        self.assertFalse(self.calls.exists())

    def test_ignores_java_files_outside_the_sources(self):
        for path in ("../Other.java", "target/Generated.java"):
            with self.subTest(path):
                self.assert_silent(self.edit(path))
                self.assertFalse(self.calls.exists())

    def test_formats_production_and_test_code(self):
        for path in (SOURCE, "src/test/java/ScoreboardTest.java"):
            with self.subTest(path):
                self.calls.unlink(missing_ok=True)
                self.assert_silent(self.edit(path))
                self.assertEqual(f"{self.project}: -q -B spotless:apply\n",
                                 self.calls.read_text())

    # --- What Claude is told ---

    def test_reports_a_reformatted_file(self):
        self.maven(f'echo "class Scoreboard {{}}" > {SOURCE}')
        result = self.edit()
        self.assertEqual((0, ""), (result.returncode, result.stderr))
        output = json.loads(result.stdout)["hookSpecificOutput"]
        self.assertEqual("PostToolUse", output["hookEventName"])
        self.assertIn(SOURCE, output["additionalContext"])

    def test_reports_a_maven_failure(self):
        self.maven('echo "WARNING: noise"; echo "[ERROR] L1 class expected"; exit 1')
        result = self.edit()
        self.assertEqual(2, result.returncode)
        self.assertIn("class expected", result.stderr)
        self.assertNotIn("noise", result.stderr)

    def test_reports_a_missing_maven(self):
        (self.bin / "mvn").unlink()
        result = self.edit()
        self.assertEqual(2, result.returncode)
        self.assertIn("not on the PATH", result.stderr)


if __name__ == "__main__":
    unittest.main()
