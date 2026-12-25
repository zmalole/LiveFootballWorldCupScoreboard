#!/usr/bin/env python3
"""Claude Code Stop hook: run all tests when Claude finishes after a code change.

  nothing changed since the last run -> finish
  green                              -> finish
  red, first time for this prompt    -> send Claude back with the errors
  still red                          -> finish and warn the user
  Maven or this hook does not work   -> finish and warn the user

Stop hooks run in parallel, so this one also starts ai_log.py, and only when
Claude may finish. Otherwise the AI.md entry would be closed too early.
"""
import hashlib
import json
import os
import shutil
import subprocess
import sys
from pathlib import Path

import atdd_guard
from format_java import maven_environment

PROJECT = Path(os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd()).resolve()
STATE = PROJECT / ".claude" / "hooks" / ".state" / "verify.json"
AI_LOG = Path(__file__).with_name("ai_log.py")
BUILT_FEATURES = PROJECT / "target" / "test-classes" / "features"
COMMAND = ["mvn", "-B", "verify"]
TIMEOUT = 240  # seconds; less than the hook timeout in settings.json
MAX_OUTPUT = 3000


class CannotVerify(Exception):
    """The tests could not be run, so the result is unknown."""


def fingerprint():
    """Hash of the paths and contents of everything that affects the tests."""
    digest = hashlib.sha256()
    for path in [PROJECT / "pom.xml", *sorted((PROJECT / "src").rglob("*"))]:
        if path.is_file() and path.name != ".DS_Store":
            content = hashlib.sha256(path.read_bytes()).hexdigest()
            digest.update(f"{path.relative_to(PROJECT)}\0{content}\n".encode())
    return digest.hexdigest()


def load_state():
    try:
        state = json.loads(STATE.read_text(encoding="utf-8"))
    except (FileNotFoundError, ValueError):
        return {}
    return state if isinstance(state, dict) else {}


def save_state(state):
    STATE.parent.mkdir(parents=True, exist_ok=True)
    temp = STATE.with_suffix(".tmp")
    temp.write_text(json.dumps(state), encoding="utf-8")
    os.replace(temp, STATE)


def find_problem():
    """Run all tests. Return what is wrong, or None if everything passes."""
    # Maven never deletes the built copy of a deleted feature file, so the
    # deleted scenarios would still run.
    shutil.rmtree(BUILT_FEATURES, ignore_errors=True)
    command = " ".join(COMMAND)
    try:
        result = subprocess.run(COMMAND, cwd=PROJECT, env=maven_environment(),
                                stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                                stderr=subprocess.STDOUT, text=True, timeout=TIMEOUT)
    except FileNotFoundError:
        raise CannotVerify("mvn is not on the PATH.")
    except subprocess.TimeoutExpired:
        raise CannotVerify(f"`{command}` took longer than {TIMEOUT} seconds.")
    if result.returncode:
        errors = [line for line in result.stdout.splitlines() if line.startswith("[ERROR]")]
        return "\n".join(errors)[:MAX_OUTPUT] or result.stdout[-MAX_OUTPUT:] or (
            f"`{command}` exited with code {result.returncode}.")
    if any(atdd_guard.FEATURES.rglob("*.feature")) and not atdd_guard.is_outdated():
        not_passed = atdd_guard.step_statuses() - {"passed"}
        if not_passed:
            return f"Some scenario steps are {', '.join(sorted(not_passed))}."
    return None


def check(data):
    """Return the hook output, or None to let Claude finish silently."""
    state = load_state()
    prompt = data.get("prompt_id")
    # Other Stop hooks, such as /goal, also set stop_hook_active.
    sent_back = (state.get("sent_back") == prompt if prompt
                 else bool(data.get("stop_hook_active")))
    current = fingerprint()
    if current == state.get("fingerprint"):
        problem = state.get("problem") if sent_back else None
    else:
        problem = find_problem()
        save_state({"fingerprint": current, "problem": problem,
                    "sent_back": prompt if problem or sent_back else None})
    if not problem:
        return None
    if sent_back:
        return {"systemMessage": "The tests are still red: `mvn verify` does not pass. "
                                 "See Claude's reply for the reason."}
    return {"decision": "block", "reason": (
        "`mvn verify` does not pass:\n\n" + problem + "\n\n"
        "If this is unintended, fix it. If red is the expected result of what the user "
        "asked for, such as scenarios without an implementation yet, change nothing and "
        "tell the user what is red and why. Do not implement more than was asked.")}


def main():
    raw = sys.stdin.read()
    try:
        output = check(json.loads(raw))
    except CannotVerify as error:
        output = {"systemMessage": f"The tests were not run. {error}"}
    except Exception as error:
        output = {"systemMessage": "The tests may not have been run: "
                                   f".claude/hooks/verify_on_stop.py failed: {error!r}"}
    if output:
        print(json.dumps(output), flush=True)
    if not output or output.get("decision") != "block":
        subprocess.run([sys.executable, str(AI_LOG)], input=raw, text=True)


if __name__ == "__main__":
    main()
