# Update the score

Source: core operation 2 in `ODDS and Data - JAVA Coding Task.pdf`

Status: not started

Depends on: [Start a new match](start-new-match.md)

## Behaviour

Replaces the score of a match in progress with the given home and away totals. The [shared rules](start-new-match.md#shared-rules) apply.

## API

```java
void updateScore(String homeTeam, String awayTeam, int homeScore, int awayScore)
```

| Rejected input | Exception |
|---|---|
| Missing or blank team name | `IllegalArgumentException` |
| Negative home or away score | `IllegalArgumentException` |
| Match not in progress | `IllegalStateException` |

## Decisions

- **The caller sends both totals, not single goals.** A missed or repeated update is put right by the next one. With goal increments, the score would stay wrong.
- **A score can go down.** A goal can be disallowed after a VAR review. The trade-off is that the library cannot detect updates that arrive in the wrong order.
- **There is no upper limit.** Any limit would be arbitrary.

## Scenarios

- [ ] The score changes to the given totals
- [ ] Only the named match changes
- [ ] The score can be lowered after a correction
- [ ] Team names match regardless of case and outer spaces
- [ ] Rejected: negative home or away score, and the old score stays (outline)
- [ ] Rejected: match not in progress, including home and away swapped (outline)
