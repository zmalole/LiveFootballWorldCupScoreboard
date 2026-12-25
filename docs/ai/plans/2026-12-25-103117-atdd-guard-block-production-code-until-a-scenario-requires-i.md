# ATDD guard: block production code until a scenario requires it

## Context

`CLAUDE.md` says "Do not write production code without a failing scenario that requires it", but nothing enforces it. A `PreToolUse` hook will check the latest Cucumber results before Claude writes to `src/main`, and block the write if no scenario is waiting to be implemented.

The hook needs real test results. The project has no `pom.xml`, and Maven is not on the PATH, so a minimal Maven and Cucumber setup is included.

## How the hook decides

It reads `target/cucumber-report.json` and compares its modification time with the files in `src/test/resources/features/`. It keeps no state of its own.

| Situation | Decision | Message to Claude |
|---|---|---|
| Target is outside `src/main` | No opinion | none |
| No `.feature` file | **Deny** | Write the scenario first |
| Report missing, unreadable, without scenarios, or older than a `.feature` file | **Deny** | Run `mvn test` |
| A scenario has a `failed`, `pending` or `undefined` step | No opinion (normal permissions apply) | none |
| Every scenario passes | **Ask the user** | All green: approve only a pure refactoring; new behaviour needs a scenario first |
| Anything else (e.g. only ambiguous or skipped steps) | **Deny** | Fix the scenario or its step definitions |

**Freshness is checked against `.feature` files only**, not all test files as the question's option text said. Otherwise there is a deadlock: step definitions that call a missing method don't compile, so no new report can be produced, so the stub that would fix it stays blocked.

The resulting cycle for each scenario:
1. Write the scenario and run `mvn test`. It is undefined, so `src/main` unlocks.
2. Add API stubs and step definitions, then run again. It now fails because the behaviour is missing.
3. Implement and run again. It is green, so further `src/main` edits ask the user.

**Shell commands:** a `Bash` call is guarded when it mentions `src/main` and contains a writing construct (`>`, `>>`, `tee`, `sed -i`, `perl -i`, `cp`, `mv`). Redirects to `/dev/null` and `2>&1` are ignored.

**Errors:** if the hook fails on a guarded target, it denies and gives the error. `onFailure: "block"` is not used, because a broken script would then also block the edits needed to repair it.

## Changes

1. **Maven setup**
   - `brew install maven`
   - `pom.xml`: Java 21, JUnit 5 Platform Suite, `cucumber-java`, `cucumber-junit-platform-engine`, Surefire. Take current stable versions from Maven Central. Test-scope dependencies only. Coordinates `org.worldcup:live-football-world-cup-scoreboard` (easy to change).
   - `src/test/java/org/worldcup/scoreboard/RunCucumberTest.java`: suite that selects `features`
   - `src/test/resources/junit-platform.properties`: glue package and `json:target/cucumber-report.json`
   - `.gitignore`: add `target/`
2. **Hook tests**: `.claude/hooks/test_atdd_guard.py`, standard `unittest`, written before the hook. Each test pipes hook JSON to the script in a temporary project. Covers every table row, relative and absolute paths, a scenario with a `Background`, and shell commands that write, only read, or redirect to `/dev/null`.
3. **Hook**: `.claude/hooks/atdd_guard.py`, Python standard library only, in the style of `ai_log.py` (`CLAUDE_PROJECT_DIR`, JSON on stdin). Returns `hookSpecificOutput.permissionDecision` with a reason that names the next step.
4. **Registration**: add to `.claude/settings.json`, leaving the existing `ai_log.py` hooks unchanged: `PreToolUse`, matcher `Write|Edit|Bash`, `python3` with `${CLAUDE_PROJECT_DIR}/.claude/hooks/atdd_guard.py`, timeout 10.
5. **`CLAUDE.md`**: a short note under "Development approach" that the hook enforces this, with the cycle order (undefined run, then stubs and steps, then red). Also say that Claude must not work around a denial.

No scenario or production code for "Start a new match" is written here.

## Known limits

- The hook proves that *some* scenario is not passing, not that it is the one the edit is for.
- Unusual shell routes, such as a Python script writing files, are not caught.
- Edits made in the IDE are not checked; hooks only see Claude's tool calls.

## Verification

1. `python3 .claude/hooks/test_atdd_guard.py` passes.
2. In a scratchpad copy of the project, run the full cycle with a throwaway scenario and real `mvn test` runs. Feed the hook an edit at each stage and expect: deny (no scenario), deny (not run), no opinion (undefined), no opinion (failing), ask (green), deny (new scenario not run).
3. In the real project, try to write a file under `src/main/java`, once with Write and once with `cat >`. Both must be denied, and no file may remain. If the hook doesn't fire, restart the session or check `/hooks`.
4. Confirm that edits under `src/test` and `docs` still work, and that `AI.md` still records prompts.
