# Split Scoreboard's helper types and static methods into their own files

## Context

`Scoreboard.java` holds the board logic, two nested types and four static helpers. You asked to move the types to their own files and the static methods to final utility classes, so that `Scoreboard` keeps only the board logic. This is a pure refactoring on top of the uncommitted "Update the score" work: behaviour and messages stay the same.

## Decisions

- **Not public:** all new types go in the existing package `org.worldcup.scoreboard` and are package-private. `Scoreboard` can use them there, so `public` is not necessary, and the library's public API stays `Scoreboard` and `Match`.
- **Two utility classes, split by subject:** one for team names, one for scores. Each is `final` with a private no-argument constructor as its only constructor.

## Change

New files in `src/main/java/org/worldcup/scoreboard/`:

| File | Content |
|---|---|
| `Side.java` | `enum Side` with `HOME`, `AWAY`. The label stays a private field, read through a new `label()` method, because other classes now need it. |
| `LiveMatch.java` | `record LiveMatch(String homeKey, String awayKey, Match match, long startNumber)` with `totalScore()` |
| `TeamNames.java` | `static String cleanName(String, Side)`, `static String key(String)`, and `isSpace(int)`, which stays private because only `cleanName` uses it |
| `Scores.java` | `static void requireNotNegative(int, Side)` |

Code and Javadoc move as they are, apart from `side.label` becoming `side.label()` and `Scoreboard::isSpace` becoming `TeamNames::isSpace`.

`Scoreboard.java` (modified):

- Remove the moved types and methods, and the `Normalizer` import.
- Call `TeamNames.cleanName(…)`, `TeamNames.key(…)` and `Scores.requireNotNegative(…)`, without static imports, so it is clear where each comes from.
- Keep `add`, `findLiveMatch` and `requireNotPlaying`, which use the board's state.

No tests or docs change: the existing tests cover all of this through the public API, including the exact messages.

All scenarios pass, so the ATDD hook will ask you to confirm each of the five `src/main` writes as a pure refactoring. I will create the four new files first, then update `Scoreboard.java` in one write.

## Verification

```shell
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn clean verify
```

All 66 tests and the format check must pass with the tests unchanged. Also check that `Scoreboard` and `Match` are still the only public types in `src/main`.
