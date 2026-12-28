# Get a summary of matches in progress

## Context

This is core operation 4 of the PRD: return the matches in progress by total score, highest first; if tied, the most recently started first.

`InMemoryScoreboard` **already keeps this order** (`SUMMARY_ORDER`, a `TreeSet`, and a start number from a counter). It was built that way for performance. What is missing:

- the `Scoreboard.getSummary()` Javadoc still says "in no particular order"
- no scenario or test checks the order

So the work is to promise the order, prove it, and update the docs. **No production logic is expected to change.** `docs/prd/get-summary.md` already settles the open questions (snapshot, counter instead of a clock, data instead of text), so there is no new design to choose.

## The red step

New scenarios will first be *undefined*, then pass as soon as their steps exist, because the behaviour is there. A normal "fails because the behaviour is missing" red is not possible. Instead, I prove that the tests can fail by breaking the code on purpose **in a copy of the project in the scratchpad**. The real `src/main` is never broken, and the ATDD guard stays in force for it.

| Deliberate break in the copy | Must be caught by |
|---|---|
| Lowest total first | Total score scenario, PRD example |
| Oldest first when tied | Tie scenario, PRD example |
| A score update assigns a new start number | "Updating a score does not make a match more recent" |
| Total added up as `int` | Unit test with very high scores |

If a break is not caught, I fix the test. If a scenario fails on the real code, that is a real bug, and I fix it through the normal red-green cycle.

## Changes

1. **Branch**: create `feature/get-summary` from the current `feature/simplify-team-names`, because the work builds on it. The uncommitted `AI.md` (written by the log hook) comes along.

2. **`src/test/resources/features/get-summary.feature`** (new), one scenario at a time:
   - An empty scoreboard gives an empty summary
   - Matches are ordered by total score, highest first (started in an order that differs from the result)
   - With equal totals, the most recently started match comes first
   - Updating a score does not make a match more recent
   - A match finished and started again counts as newly started
   - The PRD example gives exactly the expected order
   - A summary already taken does not change after a later update

3. **`src/test/java/org/worldcup/scoreboard/steps/ScoreboardSteps.java`**
   - A `summary` field, and these steps:
     - `I get the summary`, also as the Given `the summary has been taken`
     - `the score has been updated to {string} {int} - {int} {string}`
     - `the summary shows these matches in this order:`
     - `the summary is empty`
   - Move the table-to-matches code out of `theScoreboardShowsInAnyOrder` into a helper used by both table steps. All other steps are reused.

4. **`src/main/java/org/worldcup/scoreboard/Scoreboard.java`**: Javadoc only, edited while the first scenario is undefined, so the guard allows it. It promises the order, says that updating a score does not make a match more recent, and keeps "unmodifiable snapshot".

5. **`src/test/java/org/worldcup/scoreboard/ScoreboardTest.java`**: one unit test that a match at `Integer.MAX_VALUE` - `Integer.MAX_VALUE` comes before one at 1 - 0, because an `int` total would overflow. The unmodifiable list and snapshots are already tested there.

6. **Docs**
   - `docs/prd/get-summary.md`: status done, scenarios ticked, and the "already keeps them in this order" note reworded
   - `README.md`: status line only; the assumptions and trade-offs already cover the summary
   - `CLAUDE.md`: current work becomes 'Get a summary'
   - `docs/prd/start-new-match.md` stays as it is: it describes that earlier step correctly

## Not included

- "Find a team's live match", and the final benchmark run, which waits for all operations
- Committing or pushing, unless you ask

## Verification

Run with `JAVA_HOME=~/Library/Java/JavaVirtualMachines/corretto-25.0.5.1/Contents/Home`:

1. `mvn test` after the first scenario: it is reported as undefined.
2. `mvn test` after each scenario's steps: it passes.
3. The four breaks in the scratchpad copy: each makes the expected tests fail.
4. `mvn verify` on the real project: everything passes, with no undefined, pending or skipped steps, and the format check succeeds.
5. `git diff` on `src/main` shows only the Javadoc.

Then I review the diff myself and report the findings. The feature-dev workflow suggests three explorer, two or three architect and three reviewer agents. I read all the code directly, and the change is small, so I don't plan to use any. Tell me if you want the reviewers anyway.
