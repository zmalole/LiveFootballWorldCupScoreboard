# Reject team names with anything but English letters and spaces

## Context

`TeamNames` now assumes that names contain only English letters and spaces, but nothing checks it. For example, "Türkiye" is accepted, while "TÜRKİYE" counts as a different team. A validator turns the assumption into a rule, so such names are rejected instead of being compared wrongly.

**The rule:** outer whitespace is removed first, with `strip()`. The remaining name can contain only `A`-`Z`, `a`-`z` and the ordinary space, in every operation that takes a team name. Anything else throws `IllegalArgumentException`, and the scoreboard does not change.

**Consequence:** digits, hyphens, apostrophes, full stops, accents and tabs inside a name are all rejected. Tabs and line breaks around a name are fine, because `strip()` removes them. Non-breaking spaces are rejected everywhere, because `strip()` keeps them. Callers must therefore write "Ivory Coast" for "Côte d'Ivoire", "Curacao" for "Curaçao" and "Guinea Bissau" for "Guinea-Bissau".

## Code

**New class** `src/main/java/org/worldcup/scoreboard/validator/TeamNameValidator.java`. It holds both checks of a team name: the new one, and the missing or blank check that is in `TeamNames` now.

```java
/** Checks team names. Internal: not part of the library's API. */
public final class TeamNameValidator {

    private TeamNameValidator() {}

    /** @throws IllegalArgumentException if the name is missing or blank */
    public static void requireNotBlank(String team, Side side) {
        if (team == null || team.isBlank()) {
            throw new IllegalArgumentException(side.label() + " team name is missing or blank");
        }
    }

    /** @throws IllegalArgumentException if the name contains anything but English letters and spaces */
    public static void requireLettersAndSpaces(String team, Side side) {
        for (int i = 0; i < team.length(); i++) {
            char c = team.charAt(i);
            if ((c < 'a' || c > 'z') && (c < 'A' || c > 'Z') && c != ' ') {
                throw new IllegalArgumentException(
                        side.label() + " team name can contain only English letters and spaces: " + team);
            }
        }
    }
}
```

**`src/main/java/org/worldcup/scoreboard/util/TeamNames.java`** keeps cleaning and comparing names, and calls the validator:

```java
public static String cleanName(String team, Side side) {
    TeamNameValidator.requireNotBlank(team, side);
    String name = team.strip();
    TeamNameValidator.requireLettersAndSpaces(name, side);
    return name;
}
```

- `cleanName` already runs first in all three operations, so `InMemoryScoreboard` does not change.
- `Scores`, which checks for negative scores, stays in `util`. Moving it is not part of this change.
- A loop is used instead of a regular expression because this runs on every call, and speed was the reason for the last change.
- The name is checked after `strip()`, so outer whitespace that `strip()` removes never causes a rejection.
- In `TeamNames`, the class comment no longer says that it checks names, and the comment on `key` changes from "are assumed to contain" to "contain".
- `Scoreboard.java`: the Javadoc of the three methods mentions the new rejection.

## Scenarios

Add one outline to each file in `src/test/resources/features/`, using the existing steps:

- **`start-new-match.feature`**: "A match with a team name that contains other characters is rejected". Rows: `"Türkiye"`, `"Guinea-Bissau"`, `"Mexico1"`, `"Мексика"` as home team, and `"Türkiye"` as away team. The scoreboard then shows no matches.
- **`update-score.feature`, `finish-match.feature`**: the same rule with one home and one away row. The live match stays unchanged.

Also add "South Korea" against "Canada" as a scenario in `start-new-match.feature`, to show that inner spaces are accepted.

`ScoreboardTest` gets one test for the message, for home and away. It also covers the characters next to the letter ranges (`@`, `[`, `` ` ``, `{`), a tab inside a name and a non-breaking space. Another test shows that outer spaces, tabs and line breaks are accepted and removed.

## Test data that breaks the new rule

Three places generate names with digits, such as "Home 12": `ScoreboardSteps` ("Home 0-12"), `ScoreboardTest` (two tests) and `ScoreboardBenchmark`. Without a change, they would all be rejected.

Add a small test helper, `src/test/java/org/worldcup/scoreboard/TeamNumbers.java`, that writes a number with letters, one per digit (0 = A, so 12 = "BC"). Names keep their length, so benchmark results stay comparable. The threads step uses `thread * matchesPerThread + i` as its number.

## Documentation

- **`README.md`**: names must contain only English letters and spaces, and others are rejected. Add a row to "Decisions and trade-offs": comparison stays simple and fast, but callers must convert names such as "Côte d'Ivoire". Update the "Start one match" times.
- **`docs/prd/start-new-match.md`**: update the shared rule, the table of rejected input and the checklist.
- **`docs/prd/update-score.md`, `docs/prd/finish-match.md`**: update the table and the checklist.
- **`docs/prd/find-team-match.md`** (not built yet): add the same rejected input and an unticked scenario.
- **`docs/prd/performance-test.md`**: add a section with the new results, and keep the earlier ones.

## Order

1. Add the test helper and switch the generated names to it. Run `mvn test`: all should pass, as behaviour has not changed.
2. Add the outline to `start-new-match.feature` and run `mvn test`. It should fail because the names are accepted. This is the red step, and it unlocks `src/main`.
3. Add `TeamNameValidator`, call it from `TeamNames`, and run `mvn test` again: green.
4. Add the outlines for updating and finishing, and the unit test. They should pass at once, because all operations share the check. I will say so in the report, since these have no red step of their own.
5. Update the Javadoc (the hook will ask you to confirm, because everything passes) and the documentation.

## Verification

Use JDK 25 for `JAVA_HOME`.

- `mvn verify` passes with no undefined, pending or skipped steps.
- `mvn test-compile exec:exec` (about three minutes a run), just before step 3 and after it, shows what the check costs. Record the real numbers. Some slowdown is expected, as every character is now read once more.
