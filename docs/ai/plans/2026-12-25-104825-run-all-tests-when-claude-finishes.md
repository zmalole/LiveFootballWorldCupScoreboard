# Run all tests when Claude finishes

## Context

`CLAUDE.md` says a feature is done when `mvn verify` passes, but nothing runs it when Claude stops, so Claude can finish on broken code. A `Stop` hook will run it.

`Stop` covers both moments in the request: it fires each time Claude finishes responding, and `/goal` is itself a built-in `Stop` hook. It does not fire when the user interrupts or on an API error.

Decisions made by the user:
- **Red tests:** send Claude back once, then let it finish and warn the user.
- **Trigger:** only when the code changed since the last tested state.
- **Scope:** `mvn verify` (Cucumber, JUnit and the Spotless check).

## How the hook decides

New script: `.claude/hooks/verify_on_stop.py`. It hashes the paths and contents of `pom.xml` and all files under `src/` (ignoring `.DS_Store`), and compares the hash with the last run saved in `.claude/hooks/.state/verify.json` (already git-ignored). Hashing also catches IDE and shell edits.

| Situation | Result |
|---|---|
| Unchanged since the last run, and Claude was not just sent back | Finish silently, Maven not started |
| Changed, green | Finish silently, save the state |
| Red, Claude not yet sent back for this prompt | **Block**: Claude gets the errors and must fix them, or explain why red is intended (such as the ATDD red step) |
| Red again for the same prompt, changed or not | Finish, with a `systemMessage` warning to the user |
| Maven missing or timed out, or the hook itself fails | Finish, with a warning; the state is not saved, so the next stop tries again |

- **Red** means that Maven fails, or that a current Cucumber report has a step that is not `passed`. The second check enforces "no undefined, pending or skipped steps" even if Maven tolerates them.
- **"Once"** is tracked by `prompt_id` in the state file, falling back to `stop_hook_active` if the id is missing. `stop_hook_active` alone is not enough: `/goal` also sets it, which would use up the one send-back.
- The block message must not push Claude to implement scenarios that the user only asked it to write.

## Keeping AI.md correct

`ai_log.py` also runs on `Stop`. It writes the log entry and deletes the pending prompt. Hooks for one event run in parallel, so when the new hook sends Claude back, the entry would already be closed and the rest of the work would be missing from `AI.md`.

Fix: `verify_on_stop.py` replaces `ai_log.py` as the only registered `Stop` hook. It runs `ai_log.py` with the same input whenever it lets Claude finish, including after its own errors, and skips it when it blocks. `ai_log.py` itself does not change.

## Changes

1. **`.claude/hooks/test_verify_on_stop.py`**, written first, in the style of `test_format_java.py` (temporary project, fake `mvn` on the PATH). It covers every table row, a changed, added and deleted file, a new prompt after a red one, a missing `prompt_id`, a non-passing step with a successful Maven run, and that `ai_log.py` runs exactly when Claude may finish.
2. **`.claude/hooks/verify_on_stop.py`**, standard library only. Reuse:
   - `maven_environment()` from `format_java.py` (selects JDK 25), and its way of extracting `[ERROR]` lines
   - `step_statuses()` and `is_outdated()` from `atdd_guard.py`; call the latter only if a feature file exists, because it fails without the folder
   - Command `mvn -B verify`, internal timeout 240 seconds
3. **`.claude/settings.json`**: in `Stop`, replace `ai_log.py` with `verify_on_stop.py`, timeout 300. All other events keep `ai_log.py`.
4. **`CLAUDE.md`**: a short note under "Development approach": the hook runs `mvn verify` when Claude finishes after a change; if red is intended, say so and stop; never work around the hook.

## Effect on the ATDD guard

Each run refreshes `target/cucumber-report.json`, which `atdd_guard.py` reads. The rules stay the same. For example, a scenario written but not yet run becomes "undefined" at the stop, which unlocks `src/main` as a manual `mvn test` would.

## Known limits

- Claude's explanation for a red result is not checked; the user sees it with the warning.
- If `/goal` continues the turn after this hook allowed it to finish, the later work is missing from that `AI.md` entry. This limit exists today.
- Two sessions finishing at once would run Maven in the same `target/` folder.

## Verification

1. Run all three `test_*.py` files in `.claude/hooks`; all pass.
2. In a scratchpad copy with real Maven, pipe `Stop` input to the hook with a throwaway scenario in each state: undefined, pending, failing, green, badly formatted. Check each result against the table and record how long a run takes.
3. In the real project, add a temporary undefined scenario and finish the turn. Expect one send-back, then a warning. Then remove the scenario and confirm the next stop is silent. If the hook doesn't fire, check `/hooks` or restart the session.
4. Check that `AI.md` has one entry for that prompt, including the work done after the send-back.
