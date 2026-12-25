# Make the first scenario green and add JUnit tests

## Context

The scenario "A new match starts at 0 - 0" is red because `Scoreboard` is still a stub. This step implements the simplest code that makes it pass and adds JUnit tests, as you asked. As you chose, the other seven scenarios in `docs/prd/start-new-match.md` wait. So name checks, trimming, conflicts and thread safety are not part of this step.

## Steps

### 1. JUnit tests first

Create `src/test/java/org/worldcup/scoreboard/ScoreboardTest.java` (JUnit Jupiter is already in `pom.xml`):

| Test | Checks |
|---|---|
| `newScoreboardHasNoMatches` | The summary of a new scoreboard is empty |
| `startedMatchHasScoreZeroZero` | After starting Mexico - Canada, the summary is exactly `Match("Mexico", "Canada", 0, 0)` |
| `summaryDoesNotExposeInternalState` | A summary taken before a match starts stays empty afterwards, and adding to a summary throws `UnsupportedOperationException` |

Run `mvn test`. The scenario and `startedMatchHasScoreZeroZero` must fail. The other two already pass with the stub; they guard the implementation in step 2.

### 2. Implement

In `src/main/java/org/worldcup/scoreboard/Scoreboard.java`:

```java
private final List<Match> matches = new ArrayList<>();

public void startMatch(String homeTeam, String awayTeam) {
    matches.add(new Match(homeTeam, awayTeam, 0, 0));
}

public List<Match> getSummary() {
    return List.copyOf(matches);
}
```

`List.copyOf` returns the unmodifiable snapshot already decided in `docs/prd/get-summary.md`, and callers cannot change the scoreboard through it. `Match` and the step definitions stay as they are.

### 3. Record progress

Tick "A new match starts at 0 - 0" in `docs/prd/start-new-match.md`. The status stays "in progress", because seven scenarios remain.

## Verification

Run `mvn verify` with JDK 25. Expected: 4 tests pass (1 scenario and 3 JUnit tests), no steps are undefined, pending or skipped, and the format check passes.

Nothing is committed. The next scenario is "Several matches can be in progress at once".
