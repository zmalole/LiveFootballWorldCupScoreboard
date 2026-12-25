# Finish a match

Source: core operation 3 in `ODDS and Data - JAVA Coding Task.pdf`

Status: not started

Depends on: [Start a new match](start-new-match.md), [Update the score](update-score.md)

## Behaviour

Ends a match in progress and removes it from the scoreboard. Both teams are then free to start another match. The [shared rules](start-new-match.md#shared-rules) apply.

## API

```java
void finishMatch(String homeTeam, String awayTeam)
```

| Rejected input | Exception |
|---|---|
| Missing or blank team name | `IllegalArgumentException` |
| Match not in progress | `IllegalStateException` |

## Decisions

- **Finished matches are not kept.** The PRD only asks for matches in progress, and keeping results would need a rule for how long to store them. The trade-off is that the final score is gone once a match is finished, so a caller that needs it must read it first.
- **Finishing a match twice is an error.** Ignoring the second call would hide mistakes such as a misspelled team name.

## Scenarios

- [ ] A finished match leaves the scoreboard
- [ ] Other matches stay unchanged
- [ ] Both teams can start a new match afterwards, at 0 - 0
- [ ] Rejected: match never started, or already finished (outline)
- [ ] Rejected: updating the score of a finished match
