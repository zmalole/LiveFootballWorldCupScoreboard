#!/usr/bin/env python3
"""Claude Code PostToolUse hook: format Java code after each edit.

Runs Spotless (Palantir Java Format, configured in pom.xml) when a .java file
under src was written. Exit code 2 shows a failure to Claude; the edit stays.
"""
import json
import os
import subprocess
import sys
from pathlib import Path

PROJECT = Path(os.environ.get("CLAUDE_PROJECT_DIR") or os.getcwd()).resolve()
SOURCES = PROJECT / "src"
COMMAND = ["mvn", "-q", "-B", "spotless:apply"]
TIMEOUT = 50  # seconds; less than the hook timeout in settings.json
MAX_OUTPUT = 3000


def maven_environment():
    """Use JDK 25 unless JAVA_HOME is set: the formatter crashes on JDK 27.

    See https://github.com/palantir/palantir-java-format/issues/1785
    """
    env = dict(os.environ)
    if not env.get("JAVA_HOME"):
        try:
            found = subprocess.run(["/usr/libexec/java_home", "-F", "-v", "25"],
                                   capture_output=True, text=True)
            if found.returncode == 0:
                env["JAVA_HOME"] = found.stdout.strip()
        except OSError:
            pass  # not macOS: Maven picks its own JDK
    return env


def fail(reason):
    print(f"Java formatting failed, the edit was kept. {reason}", file=sys.stderr)
    sys.exit(2)


def main():
    data = json.load(sys.stdin)
    file_path = (data.get("tool_input") or {}).get("file_path")
    if not file_path:
        return
    path = Path(data.get("cwd") or PROJECT, file_path).resolve()
    if path.suffix != ".java" or not path.is_relative_to(SOURCES) or not path.exists():
        return

    before = path.read_bytes()
    try:
        result = subprocess.run(COMMAND, cwd=PROJECT, env=maven_environment(),
                                stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
                                stderr=subprocess.STDOUT, text=True, timeout=TIMEOUT)
    except FileNotFoundError:
        fail("mvn is not on the PATH.")
    except subprocess.TimeoutExpired:
        fail(f"`{' '.join(COMMAND)}` took longer than {TIMEOUT} seconds.")
    if result.returncode:
        # The cause comes first; Maven's generic help text follows it.
        errors = [line for line in result.stdout.splitlines() if line.startswith("[ERROR]")]
        fail("\n".join(errors)[:MAX_OUTPUT] or result.stdout[-MAX_OUTPUT:])

    if path.read_bytes() != before:
        print(json.dumps({"hookSpecificOutput": {
            "hookEventName": "PostToolUse",
            "additionalContext": f"Spotless reformatted {path}. "
                                 "Read it again before the next edit."}}))


if __name__ == "__main__":
    main()
