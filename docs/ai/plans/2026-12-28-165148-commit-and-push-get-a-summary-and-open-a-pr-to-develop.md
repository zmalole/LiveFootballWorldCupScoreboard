# Commit and push 'Get a summary', and open a PR to develop

## Context

"Get a summary" is finished but uncommitted. You asked for a new branch, a commit, a push and a PR into `develop`.

- **Base:** PR #12 (`feature/simplify-team-names`) is merged. `develop` on GitHub is one merge commit ahead of this work, with no file differences, so the PR will contain only the summary changes.
- **Branch:** `feature/get-summary` was created for this work, exists only locally and has no commits of its own. I use it as the new branch instead of creating a second one.
- **Review:** your `/code-review` run on this branch reported no important findings.

## Steps

1. `git fetch origin`, then `git merge --ff-only origin/develop` on `feature/get-summary`. The merge changes no files, so the uncommitted work stays as it is. If it is refused, I stop and tell you.
2. Run `mvn verify` with JDK 25. If it fails, I stop before committing.
3. **Commit 1, "Add getting a summary of matches in progress"**: the ordered summary is now promised and tested; the production logic did not change.
   - `src/main/java/org/worldcup/scoreboard/Scoreboard.java` (Javadoc only)
   - `src/test/resources/features/get-summary.feature`
   - `src/test/java/org/worldcup/scoreboard/steps/ScoreboardSteps.java`
   - `src/test/java/org/worldcup/scoreboard/ScoreboardTest.java`
   - `docs/prd/get-summary.md`, `README.md`, `CLAUDE.md`
4. **Commit 2, "Log AI use for getting a summary and update the summary"**, separate as in earlier PRs:
   - `AI.md`. Its summary paragraph still says the ordered summary is not finished, so I correct only the outdated facts there (this feature, its checks and the sixth code review), between the `ai-summary` markers. This is a small manual edit, not a full `/ai-summary` run, which only you can start. If you prefer to run it yourself, tell me and I leave the text alone. I show you the new text at the end. The figures and history belong to the log hook and stay untouched.
   - The new plan files in `docs/ai/plans/` (the feature plan, and this one once the hook saves it)
   - Before committing, I check the new log entries and plans for passwords, tokens and email addresses, because the repository is public.
5. `git push -u origin feature/get-summary`. No force push.
6. `gh pr create --base develop`, titled "Add getting a summary of matches in progress". The description covers the changes, the tests, and these notes:
   - The scenarios never failed for missing behaviour, because the order already existed. Four deliberate breaks in a copy of the project were all caught.
   - The "summary already taken does not change" scenario had no deliberate break of its own.

Both commits and the PR end with the usual Claude Code attribution.

## Not included

- Merging the PR, deleting branches, or updating the local `develop`
- "Find a team's live match" and the final benchmark run

## Verification

- `mvn verify` passes before the commits, with all 149 tests and the format check.
- `git status` is clean after the push, except for what the log hook adds to `AI.md` afterwards.
- `gh pr view` shows base `develop`, two commits, only the files above, and no conflicts.
