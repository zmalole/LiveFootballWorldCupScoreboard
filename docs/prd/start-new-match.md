# Start a new match

Source: core operation 1 in `ODDS and Data - JAVA Coding Task.pdf`

Status: done

Depends on: nothing, this is the first operation

## Behaviour

Adds a match between a home team and an away team to the scoreboard, with the score 0 - 0. Several matches can be in progress at once.

## Shared rules

These rules apply to every operation.

- **Match identity:** a match is identified by its home team and away team, in that order. "Canada - Mexico" does not identify "Mexico - Canada".
- **Team names:** a name must not be missing or blank, and can contain only English letters and spaces. Outer spaces are removed before this check, and comparison ignores case. A match shows the names as given when it started, without the outer spaces.
- **Errors:** invalid input throws `IllegalArgumentException`. A conflict with the current state of the scoreboard throws `IllegalStateException`. A rejected call changes nothing.
- **Threads:** all operations can be called from several threads at once. Each one takes effect completely or not at all.

## API

```java
void startMatch(String homeTeam, String awayTeam)
```

| Rejected input | Exception |
|---|---|
| Missing or blank team name | `IllegalArgumentException` |
| Team name with anything but English letters and spaces | `IllegalArgumentException` |
| Same team as home and away | `IllegalArgumentException` |
| Either team already in a live match | `IllegalStateException` |

The scenarios need to read the scoreboard, so this operation also adds a minimal `getSummary()` that promises no order. [Get a summary](get-summary.md) adds the ordering.

## Decisions

- **Teams identify a match, not a generated id.** A team can play only one match at a time, so the pair is unique and callers have no id to store. The trade-off is that callers must spell team names consistently.
- **A team can be in only one live match, whether home or away.** This reflects real football and catches a match started twice by mistake.
- **Names are not checked against a list of World Cup teams.** Such a list changes with every tournament and would need maintenance.
- **The scoreboard is thread-safe.** Live data for simultaneous matches is likely to arrive in parallel. A simple lock around each operation is enough, and changing a match holds it only briefly.
- **Matches are stored in a map by team name, with one entry for each of the two teams, and in a sorted set.** Thousands of matches can be live at once. The map finds any of them without a search, and the set keeps them in the order that the [summary](get-summary.md) needs. The trade-off is that every change must update both.

## Scenarios

- [x] A new match starts at 0 - 0
- [x] Several matches can be in progress at once
- [x] Outer spaces around team names are removed
- [x] A team name can consist of several words
- [x] Rejected: missing or blank home or away name (outline)
- [x] Rejected: home or away name with anything but English letters and spaces (outline)
- [x] Rejected: a team playing itself, including in different case (outline)
- [x] Rejected: a team already in a live match, as home or away (outline)
- [x] Matches started at the same time from several threads all appear
- [x] When the same match is started from several threads, exactly one start succeeds
