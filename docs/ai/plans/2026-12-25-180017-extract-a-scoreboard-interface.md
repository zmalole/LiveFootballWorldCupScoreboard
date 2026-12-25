# Extract a Scoreboard interface

## Context

You asked for an interface with all the public methods of the `Scoreboard` class, so that callers depend on the contract and not on the implementation. You chose the name `Scoreboard` for the interface, kept in the main package. The class becomes `InMemoryScoreboard`. This is a pure refactoring on top of the uncommitted work: behaviour and messages stay the same.

## Change

Both files are in `src/main/java/org/worldcup/scoreboard/`:

| File | Content |
|---|---|
| `InMemoryScoreboard.java` (from `Scoreboard.java`) | `public final class InMemoryScoreboard implements Scoreboard`. The code is unchanged, apart from `@Override` on the three public methods. They stay `synchronized`. |
| `Scoreboard.java` (new content) | `public interface Scoreboard` with `void startMatch(String homeTeam, String awayTeam)`, `void updateScore(String homeTeam, String awayTeam, int homeScore, int awayScore)` and `List<Match> getSummary()` |

**Javadoc:** the method descriptions and `@throws` move to the interface, unchanged; the class inherits them. The interface states that implementations must be safe to use from several threads, because the requirements depend on it. The class says that it keeps matches in memory and protects each operation with a lock.

**No factory method** such as `Scoreboard.create()`: callers use `new InMemoryScoreboard()`.

**Tests:** variables keep the type `Scoreboard`; only creation changes to `InMemoryScoreboard`, plus one import in the steps.

- `ScoreboardTest.java` (field)
- `ScoreboardBenchmark.java` (`startAllMatches`)
- `steps/ScoreboardSteps.java` (`new Scoreboard()` and `Scoreboard::new`)

Test classes keep their names, so the links and commands in the docs still work.

**Docs:**

- `docs/prd/performance-test.md`: two sentences about the implementation name `InMemoryScoreboard` instead of `Scoreboard`.
- `README.md`: one new row in "Decisions and trade-offs": callers use the `Scoreboard` interface, and `InMemoryScoreboard` implements it. Reason: the storage can change without changing callers. Trade-off: one more type, with only one implementation so far.

**Steps:** move `Scoreboard.java` to `InMemoryScoreboard.java`, edit it, write the interface, then update tests and docs. All scenarios pass, so the ATDD hook will ask you to confirm the `src/main` changes as a pure refactoring.

## Verification

```shell
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn clean verify
```

All 66 tests and the format check must pass, with no changes to test expectations. Also check that every public method of `InMemoryScoreboard` has `@Override`, so the interface covers all of them.
