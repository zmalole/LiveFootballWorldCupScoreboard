# Live Football World Cup Scoreboard

A plain Java library that keeps the scores of World Cup matches in progress. It has no UI, REST API or database.

**Status:** all five operations work.

## Operations

| Operation | What it does |
|---|---|
| [Start a new match](docs/prd/start-new-match.md) | Adds a match with the score 0 - 0 |
| [Update the score](docs/prd/update-score.md) | Replaces the score with new home and away totals |
| [Finish a match](docs/prd/finish-match.md) | Removes the match from the scoreboard and returns it with its final score |
| [Get a summary](docs/prd/get-summary.md) | Lists matches in progress by total score, highest first; if tied, the most recently started comes first |
| [Find a team's live match](docs/prd/find-team-match.md) | Returns the match a team is playing now; this is our [additional operation](#additional-operation-find-a-teams-live-match) |

Each linked document contains the API, the rejected input and the scenarios.

## Assumptions

The requirements leave some questions open. We assume that:

- A team can be in only one live match at a time, whether home or away.
- Home and away order matters: "Canada - Mexico" does not identify "Mexico - Canada".
- Team names must not be missing or blank, and can contain only English letters and spaces. Other names are rejected. Outer spaces are removed before this check, and comparison ignores case.
- Team names are not checked against a list of World Cup teams, because the list changes with every tournament.
- Scores cannot be negative. There is no upper limit, because any limit would be arbitrary.
- Sending the current score again is not an error, because a data feed can repeat an update.
- Only matches in progress matter, so finished matches are not kept.
- Live data for simultaneous matches can arrive in parallel, so the library must be thread-safe.
- Thousands of matches can be live at once. A World Cup has far fewer, but the library should not slow down if it is used more widely.

## Decisions and trade-offs

| Decision | Reason | Trade-off |
|---|---|---|
| The home and away teams identify a match, not a generated id | The pair is unique among live matches, and callers have no id to store | Callers must spell team names consistently |
| Team names can contain only English letters and spaces | The same name cannot be stored in different ways, as it can with accents, so comparing names stays simple and fast | Callers must convert some names, for example "Côte d'Ivoire" to "Ivory Coast" and "Guinea-Bissau" to "Guinea Bissau" |
| A score update sends both totals, not single goals | The next update puts a missed or repeated one right | Callers must know the full score |
| A score can go down | A goal can be disallowed after a VAR review | Updates that arrive in the wrong order cannot be detected |
| Finished matches are removed | Keeping them would need a rule for how long to store them | The final score is returned only once, so a caller that needs it must keep it |
| Finishing a match returns it with its final score | Reading the score first could miss an update from another thread | It differs from starting and updating a match, which return nothing |
| Invalid input and conflicts with the current state throw exceptions, and the rejected call changes nothing | Ignoring a mistake, such as a misspelled team name, would hide it | Callers must handle the exceptions, for example when they finish a match twice |
| Callers use the `Scoreboard` interface, and `InMemoryScoreboard` implements it | The way matches are stored can change without changing the callers | There is one more type, with only one implementation so far |
| Matches are stored in a map by team name, with one entry for each of the two teams, and in a sorted set | The map finds any match directly, and the set keeps the summary order | Every change must update both, and they use more memory than a list |
| The order in which matches were added decides which is more recent, not a clock | Each match gets the next number from a counter. Two matches can start in the same clock tick, and a clock can be set back | The scoreboard does not know the time a match started |
| Matches are always kept in summary order, not sorted on each call | In our measurements this made a sorted summary about 2 to 6 times faster than sorting a copied list | Starting a match takes up to about twice as long, and a score update must move the match to its new place |
| The summary is an unmodifiable snapshot | Later changes to the scoreboard cannot affect a summary already returned | Callers must ask again to see new scores |
| The library returns data, not formatted text | Callers decide how to display it | Callers must format it themselves |
| A simple lock protects each operation | It is easy to understand, and keeps the map and the sorted set consistent | Operations wait for each other. A summary holds the lock while it copies all matches, which is noticeable from about 100,000 |

## Additional operation: find a team's live match

Given a team name, this operation returns the match the team is playing now, with its current score. If the team is not playing, the result is empty rather than an error, because that is a normal answer.

```java
Scoreboard scoreboard = new InMemoryScoreboard();
scoreboard.startMatch("Mexico", "Canada");
scoreboard.updateScore("Mexico", "Canada", 0, 5);

scoreboard.findMatch("Canada"); // Mexico 0 - 5 Canada
scoreboard.findMatch("Spain"); // empty
```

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

## Performance

[ScoreboardBenchmark](src/test/java/org/worldcup/scoreboard/ScoreboardBenchmark.java) and [LiveScoreboardBenchmark](src/test/java/org/worldcup/scoreboard/LiveScoreboardBenchmark.java) measure all five operations. The run takes about 11 minutes and is not part of `mvn verify`:

```shell
mvn test-compile exec:exec
```

Average times on an Apple M1 Pro with JDK 25, a 4 GB heap and the G1 garbage collector:

| Live matches | Start a match | Update a score | Finish a match | Find a team's match | Get a summary |
|---:|---:|---:|---:|---:|---:|
| 100 | 0.12 µs | 0.19 µs | 0.08 µs | 0.04 µs | 0.0005 ms |
| 1,000 | 0.16 µs | 0.31 µs | 0.13 µs | 0.04 µs | 0.007 ms |
| 10,000 | 0.21 µs | 0.50 µs | 0.22 µs | 0.06 µs | 0.08 ms |
| 100,000 | 0.35 µs | 1.6 µs | 0.50 µs | 0.23 µs | 1.3 ms |
| 1,000,000 | 0.37 µs | 3.2 µs | 1.4 µs | 0.48 µs | 22 ms |

- The times to start and finish one match are averages: the time to fill or empty the whole scoreboard, divided by the number of matches.
- Up to 10,000 matches, every operation takes less than 0.1 ms.
- The summary time at 1,000,000 matches is only a rough value (± 14 ms). It depends on how the garbage collector has placed the matches in memory, and one long pause fell into the measurement. Other benchmarks gave 15 to 45 ms.
- Other operations wait while a summary is being copied. The benchmarks use one thread, so this waiting is not measured.

[The performance test document](docs/prd/performance-test.md) has the error margins, the comparison with earlier runs and the results for other garbage collectors.

## Use of AI

[AI.md](AI.md) describes how AI tools were used and contains the prompt history.
