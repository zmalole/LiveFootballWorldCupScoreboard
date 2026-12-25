# Commit the PRD plans, then add README.md

## Context

The five operation plans in `docs/prd` are written but not committed. The PRD also requires a `README.md` with assumptions, reasoning and trade-offs. Those decisions are already made in the plans, so the README collects them for a reviewer. The result is two separate commits on `develop`.

## Step 1: commit the existing files

Stage these files by name:

- `docs/prd/start-new-match.md`, `update-score.md`, `finish-match.md`, `get-summary.md`, `find-team-match.md`
- `AI.md` and the two new plans in `docs/ai/plans/` (`105949-commit-and-push…`, `120132-plan-the-five…`), because they record how the plans were made

Message: `Plan the five scoreboard operations`

## Step 2: create `README.md`

Only decisions already in `docs/prd`, nothing new. Sections:

1. **Intro and status**: a plain Java library for live World Cup matches. States clearly that the operations are planned and not implemented yet.
2. **Operations**: a table of the five operations, each linked to its document in `docs/prd`.
3. **Assumptions**
   - A team is in only one live match, home or away
   - Home and away order matters
   - Names must not be blank, outer spaces are removed, case is ignored, and there is no check against a World Cup team list
   - Scores cannot be negative and have no upper limit
   - Only matches in progress are kept
   - Calls can come from several threads
4. **Decisions and trade-offs**: a table with decision, reason and trade-off

   | Decision | Trade-off |
   |---|---|
   | Teams identify a match, not an id | Callers must spell names consistently |
   | Both totals are sent, and a score can go down (VAR) | Updates in the wrong order cannot be detected |
   | Finished matches are removed | The final score must be read before finishing |
   | Invalid input and state conflicts throw exceptions, including finishing twice | Callers must handle them |
   | Start counter instead of a clock | The summary does not give a start time |
   | Summary is sorted on each call | Repeated work, small for a few live matches |
   | Summary is an unmodifiable snapshot, returned as data | Callers ask again for new scores and format the text themselves |
   | One simple lock around each operation | Operations wait for each other |

5. **Additional operation: find a team's live match**: what it does, why it was chosen, and the alternatives rejected (finished results, undo, notifications).
6. **Building and AI usage**: `mvn verify` with JDK 25 and why, plus a link to `AI.md`.

The trade-offs for exceptions, counter, sorting, snapshot and lock are not spelled out in `docs/prd`; they follow directly from the decisions there.

## Step 3: commit the README

Stage only `README.md`. Message: `Add README with assumptions, reasoning and trade-offs`

Both messages end with the `Co-Authored-By: Claude Code <noreply@anthropic.com>` line.

## Not included

- **No push**, as you asked only for commits.
- The README box in `find-team-match.md` stays unticked until the feature exists. Its code still gets its own commit later, as the PRD requires.
- The log hook adds this prompt and plan to `AI.md` when I finish, so those changes stay uncommitted.

## Verification

- `git show --stat` on both commits: the first has the eight files, the second only `README.md`.
- Compare the README with the `docs/prd` files and check that every link points to an existing file.
- No Maven run, as `src` and `pom.xml` do not change.
