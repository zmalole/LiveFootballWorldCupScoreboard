#!/usr/bin/env python3
"""Claude Code PreToolUse hook: no production code before an acceptance scenario.

Guards src/main by looking at the latest Cucumber report:
  no scenario, or not run since it changed -> deny
  a scenario is failing or not implemented -> no opinion (normal permissions)
  every scenario passes                    -> ask the user (refactoring only)
"""
import json
import os
import re
import sys
from pathlib import Path

PROJECT = Path(os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd()).resolve()
PRODUCTION = PROJECT / "src" / "main"
FEATURES = PROJECT / "src" / "test" / "resources" / "features"
REPORT = PROJECT / "target" / "cucumber-report.json"
NOT_IMPLEMENTED = {"failed", "pending", "undefined"}

# Shell commands are matched by pattern, so this catches the usual ways to write
# a file, not every possible one.
QUOTED = re.compile(r"\"(?:\\.|[^\"\\])*\"|'[^']*'")
HARMLESS_REDIRECT = re.compile(r"\d*>&\d|(?:&|\d*)>>?\s*/dev/null")
SHELL_WRITE = re.compile(
    r">|(?:^|[\s;&|(])(?:(?:tee|cp|mv)\s|(?:sed|perl)\s(?:[^|;&\n]*\s)?-(?:\w*i|-in-place))")


def writes_production_code(tool, tool_input, cwd):
    if tool == "Bash":
        command = tool_input.get("command") or ""
        unquoted = HARMLESS_REDIRECT.sub(" ", QUOTED.sub("''", command))
        return "src/main" in command and bool(SHELL_WRITE.search(unquoted))
    path = tool_input.get("file_path")
    return bool(path) and Path(cwd, path).resolve().is_relative_to(PRODUCTION)


def step_statuses():
    """Statuses of all steps in the report, or an empty set if it has none."""
    try:
        features = json.loads(REPORT.read_text(encoding="utf-8"))
        return {step["result"]["status"] for feature in features
                for element in feature["elements"] for step in element["steps"]}
    except (FileNotFoundError, ValueError, KeyError, TypeError):
        return set()


def is_outdated():
    """Folders count too: their time changes when a feature file is deleted."""
    changed = max(p.stat().st_mtime for p in [FEATURES, *FEATURES.rglob("*")])
    return not REPORT.exists() or REPORT.stat().st_mtime < changed


def check():
    """Return (decision, reason), or None to leave it to the normal permissions."""
    if not any(FEATURES.rglob("*.feature")):
        return "deny", (
            "No acceptance scenario exists. Write one in src/test/resources/features/ "
            "and run `mvn test` before changing src/main.")
    statuses = step_statuses()
    if is_outdated() or not statuses:
        return "deny", (
            "The scenarios have no results newer than the feature files. Run `mvn test`, "
            "then change src/main if a scenario fails or is undefined.")
    if statuses & NOT_IMPLEMENTED:
        return None
    if statuses == {"passed"}:
        return "ask", (
            "ATDD: every scenario passes. Approve only if this is a pure refactoring; "
            "new behaviour needs a failing scenario first.")
    return "deny", (
        "No scenario is failing, but some steps are ambiguous or skipped. Fix the "
        "scenario or its step definitions and run `mvn test`.")


def main():
    data = json.load(sys.stdin)
    if not writes_production_code(data.get("tool_name"), data.get("tool_input") or {},
                                  data.get("cwd") or PROJECT):
        return
    try:
        result = check()
    except Exception as error:
        result = "deny", f"The ATDD check in .claude/hooks/atdd_guard.py failed: {error!r}"
    if result:
        print(json.dumps({"hookSpecificOutput": {
            "hookEventName": "PreToolUse",
            "permissionDecision": result[0],
            "permissionDecisionReason": result[1]}}))


if __name__ == "__main__":
    main()
