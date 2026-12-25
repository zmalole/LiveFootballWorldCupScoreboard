# Hook that records Claude Code prompts to AI.md

## Context
You want an automatic record of how AI is used in this project: each prompt plus useful session context, written to `AI.md`. Hooks are the right mechanism because Claude Code runs them itself, whatever the model does.

Your choices: prompt + work summary, plus token usage and context size; active for this project and shared; `AI.md` will be shared, so secrets are masked.

The project is currently empty and not a git repo. No hooks exist yet.

## Files to create
| File | Purpose |
|---|---|
| `.claude/settings.json` | Registers the hook events |
| `.claude/hooks/ai_log.py` | One Python script, standard library only, that handles every event |
| `.gitignore` | Ignores `.claude/hooks/.state/` (pending prompts, lock, error log) |
| `AI.md` | Created by the script on the first completed prompt |

## How it works
| Event | Action |
|---|---|
| `UserPromptSubmit` | Save the masked prompt, time, model and mode to `.state/<session_id>.json`. If an unfinished prompt is still there, write it first as "incomplete" |
| `Stop` | Build the entry, append it to `AI.md`, clear the pending state |
| `StopFailure`, `Interrupt`, `SessionEnd` | Write any pending prompt, marked with how it ended |

All use `python3` with `args: ["${CLAUDE_PROJECT_DIR}/.claude/hooks/ai_log.py"]` and a 10 s timeout.

### Entry format
```markdown
## 2026-12-25 09:39:12 +01:00 · claude-opus-5-6 · plan mode
Session `5a920127` · Claude Code 2.1.352 · branch `main` · 3m 12s · completed

**Prompt**
> Explore a capability to create a hook…

**Files changed:** `AI.md`, `src/Main.java`
**Tools:** Bash ×3, Edit ×1
**Tokens:** 87,468 input (57,862 cache read, 29,602 cache write) · 2,366 output
**Subagent tokens:** … (only if subagents ran)
**Context:** 49,341 / 200,000 (25%)

<details><summary>Claude's reply</summary> … </details>
```
Values that aren't available are left out, never guessed.

### Where values come from
- **Prompt and reply:** hook input (`prompt`, `last_assistant_message`), because the transcript can lag.
- **Turn boundaries:** transcript rows from the user row whose `promptId` equals the hook's `prompt_id`, up to the next different `promptId`.
- **Tokens:** sum of `message.usage`, counted once per `message.id` (the transcript repeats usage on every content block). Subagent files under `<session>/subagents/` are filtered by the turn's time range and reported separately.
- **Context size:** input + cache read + cache write + output of the last main-conversation response. The limit comes from `context_window.context_window_size`; without it, only the token count is shown.
- **Tools and files:** `tool_use` blocks in the turn. Files come from successful `Edit`, `Write` and `NotebookEdit` calls.
- **Automatic turns:** labelled "automatic" when the transcript's `turnOrigin` isn't `human`.

### Safeguards
- Never disrupts a session: catches all errors, always exits 0, and prints nothing to stdout (on `UserPromptSubmit`, stdout is added to Claude's context). Errors go to `.state/errors.log`.
- On `Stop`, waits up to 2 s for the final response to reach the transcript; otherwise marks the token figures "partial".
- Masks secrets **before** anything is saved, including state: common API key and token formats, JWTs, private key blocks, `Authorization` headers, `password=[REDACTED] values, and credentials in URLs.
- Project paths become relative; the home directory becomes `~`.
- Uses a file lock so parallel sessions don't corrupt `AI.md`.
- Tolerates unknown or missing transcript fields, since the format may change between versions.

## Known limits
- Files changed through shell commands aren't listed, only that Bash was used.
- Secret masking is best-effort. Review `AI.md` before committing.
- Anyone who clones the project and trusts it will have their prompts recorded too. They need `python3`; the file lock supports macOS and Linux.
- Local commands such as `/model` aren't recorded.
- This conversation's earlier prompts aren't backfilled.

## Verification
1. Validate `.claude/settings.json` with `jq`.
2. Pipe sample events into the script against a temporary project directory, checking:
   - a normal prompt then `Stop` gives one complete entry, with token totals matching a separate `jq` calculation on a copy of this session's transcript
   - an interrupted prompt is kept and marked
   - fake keys and passwords appear in neither `AI.md` nor the state files
   - malformed JSON and a missing transcript still exit 0 with empty stdout
   - two simultaneous writes produce two intact entries
3. End to end: run one short `claude -p` prompt in the project (uses a few tokens) and confirm a correct entry appears in `AI.md`; then remove that test entry.
4. Open `/hooks` to confirm registration; restart the session if the new hooks aren't listed.
