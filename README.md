# Live Football World Cup Scoreboard

A plain Java library that keeps the scores of World Cup matches in progress. It has no UI, REST API or database.

**Status:** the operations are planned but not implemented yet. This document describes the intended behaviour.

## Operations

| Operation | What it does |
|---|---|
| [Start a new match](docs/prd/start-new-match.md) | Adds a match with the score 0 - 0 |
| [Update the score](docs/prd/update-score.md) | Replaces the score with new home and away totals |
| [Finish a match](docs/prd/finish-match.md) | Removes the match from the scoreboard |
| [Get a summary](docs/prd/get-summary.md) | Lists matches in progress by total score, highest first; if tied, the most recently started comes first |
| [Find a team's live match](docs/prd/find-team-match.md) | Returns the match a team is playing now; this is our [additional operation](#additional-operation-find-a-teams-live-match) |

Each linked document contains the API, the rejected input and the planned scenarios.

## Assumptions

The requirements leave some questions open. We assume that:

- A team can be in only one live match at a time, whether home or away.
- Home and away order matters: "Canada - Mexico" does not identify "Mexico - Canada".
- Team names must not be missing or blank. Outer spaces are removed and comparison ignores case.
- Team names are not checked against a list of World Cup teams, because the list changes with every tournament.
- Scores cannot be negative. There is no upper limit, because any limit would be arbitrary.
- Only matches in progress matter, so finished matches are not kept.
- Live data for simultaneous matches can arrive in parallel, so the library must be thread-safe.

## Decisions and trade-offs

| Decision | Reason | Trade-off |
|---|---|---|
| The home and away teams identify a match, not a generated id | The pair is unique among live matches, and callers have no id to store | Callers must spell team names consistently |
| A score update sends both totals, not single goals | The next update puts a missed or repeated one right | Callers must know the full score |
| A score can go down | A goal can be disallowed after a VAR review | Updates that arrive in the wrong order cannot be detected |
| Finished matches are removed | Keeping them would need a rule for how long to store them | A caller that needs the final score must read it before finishing the match |
| Invalid input and conflicts with the current state throw exceptions, and the rejected call changes nothing | Ignoring a mistake, such as a misspelled team name, would hide it | Callers must handle the exceptions, for example when they finish a match twice |
| A start counter decides which match is more recent, not a clock | Two matches can start in the same clock tick, and a clock can be set back | The scoreboard does not know the time a match started |
| The summary is sorted on each call | Few matches are live at once, so a permanently sorted structure is not worth the complexity | The sorting is repeated even if nothing changed |
| The summary is an unmodifiable snapshot | Later changes to the scoreboard cannot affect a summary already returned | Callers must ask again to see new scores |
| The library returns data, not formatted text | Callers decide how to display it | Callers must format it themselves |
| A simple lock protects each operation | It is easy to understand and enough for a few live matches | Operations wait for each other, including those that only read |

## Additional operation: find a team's live match

Given a team name, this operation returns the match the team is playing now, with its current score. If the team is not playing, the result is empty rather than an error, because that is a normal answer.

We chose it because:

- Following one team is a common need. Without this operation, every caller would have to search the summary.
- A team can be in only one live match, so there is never more than one answer.
- It only reads existing data, so the scoreboard has nothing new to store.

We also considered:

- **Results of finished matches:** needs a rule for how long to keep them.
- **Undoing the last score update:** overlaps with sending a corrected score.
- **Notifications about score changes:** raises questions about threads and failing listeners.

## Building

Run Maven with JDK 25:

```shell
mvn verify
```

This runs the tests and checks the code format. The formatter [crashes on JDK 27](https://github.com/palantir/palantir-java-format/issues/1785), so `JAVA_HOME` must point to JDK 25.

## Use of AI

[AI.md](AI.md) describes how AI tools were used and contains the prompt history.
