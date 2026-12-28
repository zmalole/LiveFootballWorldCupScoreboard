# Finish a match

Source: core operation 3 in `ODDS and Data - JAVA Coding Task.pdf`

Status: done

Depends on: [Start a new match](start-new-match.md), [Update the score](update-score.md)

## Behaviour

Ends a match in progress, removes it from the scoreboard and returns it with its final score. Both teams are then free to start another match. The [shared rules](start-new-match.md#shared-rules) apply.

## API

```java
Match finishMatch(String homeTeam, String awayTeam)
```

| Rejected input | Exception |
|---|---|
| Missing or blank team name | `IllegalArgumentException` |
| Team name with anything but English letters and spaces | `IllegalArgumentException` |
| Match not in progress | `IllegalStateException` |

## Decisions

- **Finished matches are not kept.** The PRD only asks for matches in progress, and keeping results would need a rule for how long to store them. The trade-off is that the scoreboard forgets the final score, so a caller that needs it must keep the returned match.
- **The finished match is returned.** Otherwise callers would have to read the final score before finishing the match, and an update from another thread in between would be missed.
- **Finishing a match twice is an error.** Ignoring the second call would hide mistakes such as a misspelled team name.

## Scenarios

- [x] A finished match leaves the scoreboard
- [x] Finishing a match returns its final score
- [x] Other matches stay unchanged
- [x] Both teams can start a new match afterwards, at 0 - 0
- [x] Rejected: match not in progress, including home and away swapped, teams from different matches, and the same team twice (outline)
- [x] Rejected: match already finished
- [x] Rejected: updating the score of a finished match
- [x] Rejected: missing or blank home or away name (outline)
- [x] Rejected: home or away name with anything but English letters and spaces (outline)
- [x] Team names match regardless of case and outer spaces (outline)
- [x] When the same match is finished from several threads, exactly one finish succeeds
