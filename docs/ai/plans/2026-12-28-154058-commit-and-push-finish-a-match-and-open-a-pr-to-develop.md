# Commit and push 'Finish a match', and open a PR to develop

## Context

'Finish a match' is implemented and tested but uncommitted. You asked for a feature branch, a commit, a push and a PR to `develop`.

- The branch already exists: `feature/finish-match`, created from `develop` for this work. It is level with `origin/develop` (`b96d0ea`) and not pushed yet, so I will use it instead of creating another.
- I have now read the test and documentation diffs too, and found nothing to fix. Your `/code-review` run also reported no important findings.
- The repository is public. A search of the changes found no email address, password or token.

No source, test or documentation content changes in this plan.

## Steps

1. Run `mvn clean verify` on JDK 25. If it fails, stop and tell you.
2. Commit in two parts, as for the previous features, staging files by name:
   - **`Add finishing a match`**: `Scoreboard.java`, `InMemoryScoreboard.java`, `ScoreboardTest.java`, `ScoreboardSteps.java`, `finish-match.feature`, `docs/prd/finish-match.md`, `README.md`, `CLAUDE.md`. The body says that `finishMatch` removes the match and returns it with its final score, why it is returned, and what is rejected.
   - **`Log AI use for finishing a match`**: `AI.md`, plus any new plan files the logging hook has written to `docs/ai/plans`. This includes the entries left over from the update score PRs.
   - Both end with `Co-Authored-By: Claude Code <noreply@anthropic.com>`.
3. Push with `git push -u origin feature/finish-match`.
4. Open the PR with `gh pr create --base develop --head feature/finish-match`, titled **Add finishing a match**. The body follows PR #7:
   - **Changes:** the new operation and its return value, rejected calls, documentation, AI log
   - **Tests:** the verify result and the simultaneous finish checks
   - **Notes:** `Scoreboard` has a new method, so any other implementation must add it; the final score is returned only once; finishing a match has no benchmark yet
   - Ends with `🤖 Generated with [Claude Code](https://claude.com/claude-code)`

I will not merge the PR. The logging hook will change `AI.md` again after this prompt, and that change stays uncommitted for the next branch. The written summary at the top of `AI.md` is not refreshed here; `/ai-summary` does that.

## Verification

- `mvn clean verify` passes with 93 tests, none skipped
- `git status -sb` shows the branch level with its remote, with no feature files left uncommitted
- `gh pr view` shows base `develop`, two commits and the expected files
