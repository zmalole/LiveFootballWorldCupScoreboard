# Get a summary of matches in progress

Source: core operation 4 in `ODDS and Data - JAVA Coding Task.pdf`

Status: not started

Depends on: [Start a new match](start-new-match.md), [Update the score](update-score.md), [Finish a match](finish-match.md)

## Behaviour

Returns the matches in progress, ordered by:

1. Total score (home + away), highest first
2. If tied, the most recently started match first

The [shared rules](start-new-match.md#shared-rules) apply.

## API

```java
List<Match> getSummary()

record Match(String homeTeam, String awayTeam, int homeScore, int awayScore)
```

The minimal `getSummary()` from [Start a new match](start-new-match.md) already returns the matches. This operation adds the ordering.

## Decisions

- **The summary is an unmodifiable snapshot.** Later changes to the scoreboard do not affect a summary that was already returned, and changing the list is not possible.
- **"Most recently started" uses a start counter, not a clock.** Two matches can start within the same clock tick, and a clock can be set back. The counter always gives a clear order.
- **Matches are sorted on each call.** Few World Cup matches are live at once, so keeping them permanently sorted is not worth the complexity.
- **The library returns data, not formatted text.** Callers decide how to display it.

## PRD example

Matches started in this order, with these scores:

| Started | Match | Total |
|---|---|---|
| 1 | Mexico 0 - 5 Canada | 5 |
| 2 | Spain 10 - 2 Brazil | 12 |
| 3 | Germany 2 - 2 France | 4 |
| 4 | Uruguay 6 - 6 Italy | 12 |
| 5 | Argentina 3 - 1 Australia | 4 |

Expected summary:

1. Uruguay 6 - 6 Italy
2. Spain 10 - 2 Brazil
3. Mexico 0 - 5 Canada
4. Argentina 3 - 1 Australia
5. Germany 2 - 2 France

## Scenarios

- [ ] An empty scoreboard gives an empty summary
- [ ] Matches are ordered by total score, highest first
- [ ] With equal totals, the most recently started match comes first
- [ ] Updating a score does not make a match more recent
- [ ] A match finished and started again counts as newly started
- [ ] The PRD example gives exactly the expected order
- [ ] A summary already taken does not change after later updates
