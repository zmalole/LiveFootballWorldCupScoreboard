# Move the model and utility classes into nested packages

## Context

`org.worldcup.scoreboard` now holds six files. You asked for nested `model` and `util` packages, with `Scoreboard` as the only file left in the main package. This is a pure refactoring on top of the uncommitted work: behaviour and messages stay the same.

## Change

In `src/main/java/org/worldcup/scoreboard/`:

| Package | Files |
|---|---|
| `org.worldcup.scoreboard` | `Scoreboard` |
| `org.worldcup.scoreboard.model` | `Match`, `LiveMatch`, `Side` |
| `org.worldcup.scoreboard.util` | `TeamNames`, `Scores` |

**Visibility:** Java gives nested packages no special access to each other, so these must become `public`:

- `LiveMatch` and `totalScore()`
- `Side` and `label()`
- `TeamNames`, `cleanName` and `key`
- `Scores` and `requireNotNegative`

`isSpace`, the `label` field and both utility constructors stay private.

**Consequences:**

- Users of the library can now see four internal types. I will add "Internal: not part of the library's API." to the Javadoc of each. Only a `module-info.java` could really hide them; that is not part of this change.
- `Match` is part of the API, so its import becomes `org.worldcup.scoreboard.model.Match`.

**Steps:**

1. Move the five files with one `mv` command, then edit the package line, imports, visibility and Javadoc in each.
2. Add the imports to `Scoreboard.java`. Its code does not change.
3. Update the `Match` import in `steps/ScoreboardSteps.java`, and add it to `ScoreboardTest.java` and `ScoreboardBenchmark.java`. Test files stay in their current packages; I read your request as being about the main sources.

No docs change: none of them name the package of `Match`.

All scenarios pass, so the ATDD hook will ask you to confirm the move and each `src/main` edit as a pure refactoring.

## Verification

```shell
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn clean verify
```

All 66 tests and the format check must pass, with only imports changed in the test code. Also check that `Scoreboard.java` is the only file directly in the main package.
