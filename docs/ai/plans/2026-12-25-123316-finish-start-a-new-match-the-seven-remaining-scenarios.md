# Finish "Start a new match": the seven remaining scenarios

## Context

`docs/prd/start-new-match.md` lists eight scenarios and only the first is done. `Scoreboard.startMatch` still accepts blank names, a team playing itself and a team that is already playing, and it is not thread-safe. This plan adds the other seven Cucumber scenarios and, as you chose, the code that makes them pass. The feature is then complete.

## Files

- `src/test/resources/features/start-new-match.feature`: seven new scenarios
- `src/test/java/org/worldcup/scoreboard/steps/ScoreboardSteps.java`: new steps
- `src/main/java/org/worldcup/scoreboard/Scoreboard.java`: the behaviour
- `src/test/java/org/worldcup/scoreboard/ScoreboardTest.java`: JUnit tests
- `docs/prd/start-new-match.md` and `README.md`: progress

`Match` does not change.

## Scenarios, in order

For each one: write the scenario and steps, run `mvn test` and see it fail for the right reason, implement, run again, tick it in the PRD document.

| # | Scenario | Example data | Change in `Scoreboard` |
|---|---|---|---|
| 2 | Several matches can be in progress at once | Mexico - Canada, then Spain - Brazil; both shown at 0 - 0, in any order | None: it should pass as soon as its steps exist |
| 3 | Outer spaces around team names are removed | `"  Mexico "` and `" Canada  "` are shown as Mexico and Canada | `strip()` both names |
| 4 | Rejected: missing or blank name (outline) | Missing, `""` and `"   "`, each as home and as away | `IllegalArgumentException` |
| 5 | Rejected: a team playing itself (outline) | Mexico with `Mexico`, `MEXICO` and `" mexico "` | `IllegalArgumentException`, using `equalsIgnoreCase` |
| 6 | Rejected: a team already in a live match (outline) | With Mexico - Canada live: each team again as home and as away, in different case, the same match again, and the match reversed | `IllegalStateException` |
| 7 | Matches started at the same time from several threads all appear | Many different matches, released together | `synchronized` on `startMatch` and `getSummary` |
| 8 | The same match started from several threads: exactly one start succeeds | Repeated over many fresh scoreboards; every other start is rejected as a conflict | The same lock |

Every rejection scenario also checks that the scoreboard is unchanged.

**Exception to one at a time:** 7 and 8 are written together. The same lock fixes both, so if 7 went first, 8 would never be seen failing. If the race does not show up reliably without the lock, I raise the number of threads or repetitions before adding it.

## Steps

- The existing "I start a match" step stays, so an unexpected exception still fails its scenario. Rejections use a separate "I try to start a match" step that records the exception.
- "The match is rejected as invalid input" expects `IllegalArgumentException`; "the match is rejected as a conflict" expects `IllegalStateException`. The feature file names no classes.
- A small `{team}` parameter type accepts a quoted name or the word `missing`, which becomes `null`.
- The thread steps release all threads from one latch, use a timeout, and collect every outcome so that no failure is lost.

## JUnit tests

Written before the code they cover, and limited to what the scenarios do not show:

- A name keeps its case and inner spaces.
- Exception messages name the problem and the team.
- Invalid input is reported before a conflict.
- Reading the summary while other threads start matches never fails (written with 7 and 8).

## Documents

- `start-new-match.md`: all scenarios ticked, status "done".
- `README.md`: the status line says that starting a match works and the other operations are planned. The assumptions already cover every rule used here.

## Verification

- `mvn verify` with JDK 25 is green: no undefined, pending or skipped steps, and the format check passes.
- The thread scenarios pass in several repeated runs.

Nothing is committed.
