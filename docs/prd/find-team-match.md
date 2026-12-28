# Find a team's live match

Source: core operation 5 (one additional operation of our choice) in `ODDS and Data - JAVA Coding Task.pdf`

Status: not started

Depends on: [Start a new match](start-new-match.md), [Update the score](update-score.md), [Finish a match](finish-match.md)

## Behaviour

Returns the match a team is playing right now, with its current score, or nothing if the team is not playing. The [shared rules](start-new-match.md#shared-rules) apply.

## Why this feature

- Following one team is a common need. Without this operation, every caller would have to search the summary.
- A team can be in only one live match, so there is never more than one answer.
- It only reads existing data, so the scoreboard has nothing new to store.

Alternatives considered: results of finished matches (needs a rule for how long to keep them), undoing the last score update (overlaps with sending a corrected score), and notifications about score changes (raises questions about threads and failing listeners).

## API

```java
Optional<Match> findMatch(String team)
```

| Rejected input | Exception |
|---|---|
| Missing or blank team name | `IllegalArgumentException` |
| Team name with anything but English letters and spaces | `IllegalArgumentException` |

## Decisions

- **A team that is not playing gives an empty result, not an error.** This is a normal answer to the question, unlike updating a match that does not exist.
- **The result is a snapshot**, like the matches in the summary.

## Scenarios

- [ ] Finds the match when the team plays at home or away (outline)
- [ ] Shows the current score
- [ ] Ignores case and outer spaces in the team name
- [ ] Finds nothing when the team is not playing
- [ ] Finds nothing after the match is finished
- [ ] Rejected: missing or blank team name (outline)
- [ ] Rejected: team name with anything but English letters and spaces (outline)

## Required by the PRD

- [ ] `README.md` explains the feature and why it was chosen
- [ ] A distinct git commit introduces the feature
