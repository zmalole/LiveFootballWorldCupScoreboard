# Get a summary of matches in progress

Source: core operation 4 in `ODDS and Data - JAVA Coding Task.pdf`

Status: done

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

[Start a new match](start-new-match.md) added a minimal `getSummary()` and already kept the matches in this order, but did not promise it. This operation promises the order in the API and covers it with scenarios. The production logic did not change.

## Decisions

- **The summary is an unmodifiable snapshot.** Later changes to the scoreboard do not affect a summary that was already returned, and changing the list is not possible.
- **"Most recently started" uses the order in which matches were added, not a clock.** Two matches can start within the same clock tick, and a clock can be set back. Each match gets the next number from a counter when it starts, and keeps it when its score changes.
- **Matches are always kept in summary order.** In our measurements this made a sorted summary about 2 to 6 times faster than sorting a copied list. The trade-offs are that starting a match takes up to about twice as long, a score update must move the match to its new place, and the lock is held while all matches are copied.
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

- [x] Matches are ordered by total score, highest first
- [x] With equal totals, the most recently started match comes first
- [x] Updating a score does not make a match more recent
- [x] A match finished and started again counts as newly started
- [x] The PRD example gives exactly the expected order
- [x] An empty scoreboard gives an empty summary
- [x] A summary already taken does not change after a later update
