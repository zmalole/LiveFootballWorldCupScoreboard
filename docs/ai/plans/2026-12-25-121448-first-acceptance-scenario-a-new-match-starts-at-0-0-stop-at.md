# First acceptance scenario: a new match starts at 0 - 0 (stop at red)

## Context

"Start a new match" is the first PRD operation, and no feature file or production code exists yet. This step takes its first scenario from `docs/prd/start-new-match.md` to a verified red. As you chose, it stops there so you can review the scenario and API before any implementation. The other seven scenarios wait.

## Steps

### 1. Specify

Create `src/test/resources/features/start-new-match.feature`:

```gherkin
Feature: Start a new match

  Scenario: A new match starts at 0 - 0
    Given an empty scoreboard
    When I start a match between home team "Mexico" and away team "Canada"
    Then the scoreboard shows "Mexico" 0 - 0 "Canada"
```

Run `mvn test`. The scenario is reported as undefined, which unlocks `src/main` in the ATDD hook.

### 2. Add API stubs

In `src/main/java/org/worldcup/scoreboard/`, with the signatures from the PRD documents:

- `Match.java`: `public record Match(String homeTeam, String awayTeam, int homeScore, int awayScore)`
- `Scoreboard.java`: a public final class
  - `void startMatch(String homeTeam, String awayTeam)` does nothing
  - `List<Match> getSummary()` returns `List.of()`

The stubs don't throw, so the scenario fails in its Then step on the missing match, not on an exception in the When step. Validation, storage and locking are left for the scenarios that need them.

### 3. Add step definitions

Create `src/test/java/org/worldcup/scoreboard/steps/ScoreboardSteps.java`:

- One step method per line of the scenario. Cucumber creates a new instance for each scenario, so a `Scoreboard` field is enough to share state.
- The Then step compares the whole summary: `assertEquals(List.of(new Match(home, away, homeScore, awayScore)), scoreboard.getSummary())`. This also catches extra matches and swapped teams.
- The `steps` subpackage means the steps can only use the library's public API. The existing setting `cucumber.glue=org.worldcup.scoreboard` already covers it.

### 4. Verify red

Run `mvn test` again and stop.

### 5. Record progress

In `docs/prd/start-new-match.md`, change the status to "in progress". The scenario stays unticked until it is green. `README.md` needs no change, because this scenario adds no new assumption.

## Verification

- First run: the scenario is **undefined**.
- Second run: Given and When pass, and Then fails with an assertion error: expected `[Match[homeTeam=Mexico, awayTeam=Canada, homeScore=0, awayScore=0]]`, but was `[]`. There are no compile errors or undefined steps.
- `mvn spotless:check` passes.
- The stop hook will report red once. This is intended, so I will change nothing in response.

Nothing is committed. The next step, after your review, is green: the simplest `Scoreboard` that stores a started match.
