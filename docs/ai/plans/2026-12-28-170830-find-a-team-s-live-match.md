# Find a team's live match

## Context

This is core operation 5 of the PRD, the one additional operation of our choice, and the last one to build. Given a team name, it returns the match the team is playing now, or nothing if it is not playing. Without it, callers would have to search the summary.

`docs/prd/find-team-match.md` settles the behaviour. `InMemoryScoreboard` already keeps every match under both of its teams in `matchesByTeam`, so nothing new is stored and the lookup is direct.

Your decisions:

- **Name check:** the validator takes a label, so the message here is "Team name is missing or blank", without "Home" or "Away".
- **Benchmarks:** the final run is a separate change, later.

## Production code

```java
// Scoreboard, with Javadoc: either side, snapshot, empty if not playing, IllegalArgumentException
Optional<Match> findMatch(String team);

// InMemoryScoreboard
@Override
public synchronized Optional<Match> findMatch(String team) {
    String key = TeamNames.key(TeamNames.cleanName(team));
    return Optional.ofNullable(matchesByTeam.get(key)).map(LiveMatch::match);
}
```

| File in `src/main/java/org/worldcup/scoreboard/` | Change |
|---|---|
| `Scoreboard.java`, `InMemoryScoreboard.java` | `findMatch`, as above |
| `validator/TeamNameValidator.java` | Both methods take `String label` instead of `Side`; messages start with the label |
| `util/TeamNames.java` | New `cleanName(String team)` with the label "Team name". It shares its code with `cleanName(team, side)`, which stays and gives the same messages as now |
| `model/Side.java` | New `teamNameLabel()` ("Home team name"), built once in the constructor, so that starting a match does not build a string on every call. `label()` stays for `Scores` |

## Steps

1. **Branch:** `git fetch`, then create `feature/find-team-match` from `origin/develop` (PR #13 is merged). The uncommitted `AI.md` and plan file come along. If git refuses, I stop and tell you.
2. **Scenarios**, one at a time, in the new `src/test/resources/features/find-team-match.feature`:

   | Scenario | Expected first result |
   |---|---|
   | Finds the match when the team plays at home or away (outline, with a second match in progress) | Undefined, then red against a stub that returns empty |
   | Ignores case and outer spaces (outline) | Red: outer spaces are not removed yet |
   | Rejected: missing or blank name (outline) | Probably passes at once, because `cleanName` also checks the name |
   | Rejected: other characters than English letters and spaces (outline) | Same |
   | Shows the current score after an update | Passes at once |
   | Finds nothing when the team is not playing | Passes at once |
   | Finds nothing after the match is finished, for both teams (outline) | Passes at once |

3. **Steps in `ScoreboardSteps.java`:** `I look for the match of team {team}`, `I try to look for the match of team {team}`, `the found match is {string} {int} - {int} {string}` and `no match is found`. "Search" joins the existing "is rejected as invalid input" step. All Given steps are reused.
4. **Unit tests**
   - `ScoreboardTest`: exact rejection messages; a found match does not change after a later update or finish; while one thread updates a score, readers that look up the home and away team in turn never see it go back or half updated
   - `TeamNamesTest`: `cleanName(team)` cleans the name and gives the messages without a side
   - `TeamNameValidatorTest`: adapted to labels
   - The home and away messages in the other tests must pass **unchanged**, which shows that the label change alters nothing for callers
5. **Docs**
   - `docs/prd/find-team-match.md`: status done, scenarios and the README item ticked. "A distinct git commit" stays open until the commit exists
   - `README.md`: status line says all operations work. The section on the feature and why we chose it already exists; I add a short usage example
   - `CLAUDE.md`: current work becomes 'Find a team's live match'

## Proving the scenarios that never fail

Several scenarios pass as soon as their steps exist. To show they can fail, I break the code on purpose in a copy of the project in the scratchpad, never in the real `src/main`:

| Break in the copy | Must be caught by |
|---|---|
| Find only the home team's match | Home or away outline |
| A score update does not replace the match stored under the away team | Current score scenario |
| Finishing leaves the away team's entry behind | "Finds nothing after the match is finished" |
| No name check in `findMatch` | Both rejection outlines |
| Not playing throws an exception | "Finds nothing when the team is not playing" |
| `findMatch` without `synchronized` | Concurrency unit test, though a race may not show in every run |

To catch the second break, the current score scenario looks up both teams. If a break is not caught, I improve the test, or tell you if that is not possible.

## Verification

With `JAVA_HOME=~/Library/Java/JavaVirtualMachines/corretto-25.0.5.1/Contents/Home`:

1. `mvn test` after each scenario and its steps, with the results above.
2. The breaks in the scratchpad copy.
3. `mvn verify` on the real project: everything passes, with no undefined, pending or skipped steps, and the format check succeeds.

Then I review the diff myself and report what I find. The feature-dev workflow also suggests explorer, architect and reviewer agents. The project is small and I read all its production code, so I don't plan to use any. Tell me if you want the reviewers anyway.

## Not included

- The final benchmark run
- Committing, pushing or opening a PR, unless you ask. The PRD requires a distinct commit for this feature, so it should not be mixed with other changes
