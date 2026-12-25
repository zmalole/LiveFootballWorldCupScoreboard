# Extend the AI.md hook to cover the task requirements

## Context
The task asks for an `AI.md` with a short summary of AI use, the prompt history with context, and any artifact that guided the implementation. The hook is installed and running in this session, but it covers only part of that:

| Requirement | Now | Gap |
|---|---|---|
| Short summary of how AI tools were used | Missing | No summary at all |
| Prompt history and context | Mostly covered | Answers to Claude's questions and feedback on plans aren't recorded, though they are your input too. Your first prompt came before the hook was active |
| Artifacts that guided the implementation | Missing | Approved plans live in `~/.claude/plans`, outside the project. Documents Claude read aren't listed |

Your choices: automatic figures plus an `/ai-summary` command; plans copied to `docs/ai/plans/` and linked; earlier history added.

## Resulting AI.md
```markdown
# AI usage log

## Summary
<!-- ai-summary:start -->
_Not written yet. Run `/ai-summary`._
<!-- ai-summary:end -->

<!-- ai-figures:start -->
- **Prompts:** 12 in 3 sessions, 2026-12-25 to 2026-12-28
- **Models:** claude-opus-5-6 ×12
- **Tools:** Bash ×40, Edit ×22, …
- **Tokens:** … input · … output (subagents: …)
- **Files changed:** 14

### Artifacts
- Plan: [Hook that records…](docs/ai/plans/2026-12-25-0948-hook-that-records.md)
- Document: `docs/task.md`
<!-- ai-figures:end -->

## Prompt history
### 2026-12-25 09:39:40 +01:00 · …
```
Each entry also gains, when present:
- **Your input during the work:** each question with your answer, and any feedback given when declining a plan or tool call
- **Plan approved:** link to the saved copy

## Changes

### 1. `.claude/hooks/ai_log.py`
Reuse `clean`, `blocks`, `turn_rows`, `usages`, `total`, `tools_and_files` and the lock in `append_entry`.

- **Your input:** new `user_input(turn)`. Reads `toolUseResult.answers` for `AskUserQuestion`, and the text after `the user said:` in rejected tool results. Masked like prompts.
- **Plans:** new `save_plans(turn)`. For each successful `ExitPlanMode`, writes the masked `toolUseResult.plan` (the approved version) to `docs/ai/plans/<date>-<time>-<title>.md`. A later approval gets its own file, so revisions are kept.
- **Documents:** project files of type `.md`, `.txt`, `.pdf`, `.docx` or `.adoc` that Claude read, plus `CLAUDE.md` if there is one. Excludes `AI.md` and `docs/ai/`.
- **Figures:** each entry ends with a hidden `<!-- ai-log {json} -->` line holding its numbers. After adding an entry, the hook totals those lines and rewrites only the text between the `ai-figures` markers. Prompt text can't fake such a line, because it is always quoted with `>`.
- **Safe rewriting:** under the existing lock, through a temporary file and `os.replace`. Text outside the figures markers is never changed. If the markers were removed, the hook only appends.
- **Subagent tokens:** add an end time to `subagent_usages`, so the import doesn't count later subagents.
- Entry headings move from `##` to `###`.

No new hook events are needed, so `.claude/settings.json` stays as it is.

### 2. `.claude/skills/ai-summary/SKILL.md` (new)
The `/ai-summary` command, started only by you (`disable-model-invocation: true`). Claude reads `AI.md` and the linked plans, then replaces only the text between the `ai-summary` markers with 5–8 sentences: which tools were used, for what, how you directed and checked the work, and what was changed or rejected. It must use only what the log shows and must not claim reviews or tests that aren't recorded.

### 3. Add the earlier history
A one-time script in the scratchpad imports the hook's functions and adds the first prompt (09:39), its answers, plan feedback and approved plan from this session's transcript. The entry is marked "added afterwards from the transcript". It runs before this turn ends, so the order stays chronological. The `/compact` command and the removed `claude -p` test aren't added.

## To check while implementing
- Whether a message sent while Claude is working triggers `UserPromptSubmit` or appears only in the transcript. If only in the transcript, record it under "Your input during the work".
- How files mentioned with `@` appear in the transcript, so they count as documents.

## Known limits
- Secret masking is best-effort, and now also applies to saved plans. Review `AI.md` and `docs/ai/` before committing.
- Work done with other AI tools isn't recorded. Add it to the summary by hand.
- The task brief itself isn't in the project. Saving it as, say, `docs/task.md` and having Claude read it would list it as an artifact.

## Verification
1. Extend `test_ai_log.py` in the scratchpad and run it with all existing checks, using a copy of this session's transcript. New checks:
   - the three answers and the "Show the content of ai_log.py file" feedback appear in the entry
   - the approved plan is saved once, and its link works
   - the declined plan isn't saved
   - totals equal the sum of the entries, also after 8 parallel writes
   - a hand-written summary survives later entries
   - removed markers don't cause errors or lost text
   - fake secrets in answers, feedback and plans are masked
2. Run the import, then check `AI.md` and `docs/ai/plans/` for correct content, order and leftover secrets.
3. When this turn ends, the live hook should add this prompt. Confirm that at the start of the next one.
4. You run `/ai-summary` when the project work is done, then review the text.
