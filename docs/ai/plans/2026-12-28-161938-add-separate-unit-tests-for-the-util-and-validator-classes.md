# Add separate unit tests for the `util` and `validator` classes

## Context

`TeamNames`, `Scores` and `TeamNameValidator` are tested only through the scoreboard, in `ScoreboardTest` and the Cucumber scenarios. Tests of their own show directly which class is wrong when something breaks, and cover details that are awkward to reach through the scoreboard.

The behaviour does not change, so there is no new scenario, no red step and no edit to `src/main`. The new tests should pass at once.

## New test classes

All are under `src/test/java/org/worldcup/scoreboard/`, in the same packages as the classes they test. They use plain JUnit in the style of `ScoreboardTest`, with `@ParameterizedTest` where only the data varies (`junit-jupiter` already includes it, so `pom.xml` does not change).

**`validator/TeamNameValidatorTest.java`**
- `requireNotBlank`: rejects null, an empty name, spaces, and tabs or line breaks; accepts "Mexico" and " Mexico ".
- `requireLettersAndSpaces`: accepts "AZ", "az", "South Korea" and outer spaces. Rejects the characters next to the letter ranges (`@`, `[`, `` ` ``, `{`), a digit, hyphen, apostrophe, accented letter, Cyrillic letter, tab and non-breaking space.
- It also rejects a wrong character at the start, in the middle and at the end of the name.
- Both messages are checked in full, for home and away.

**`util/TeamNamesTest.java`**
- `cleanName`: removes outer spaces, tabs and line breaks; keeps case and inner spaces; rejects a missing or blank name and a name with other characters. The message shows the name without its outer spaces.
- `key`: is the same for "Mexico", "MEXICO" and "mexico"; differs for different teams, and for "South Korea" and "SouthKorea".
- `key` does not depend on the computer's language: with Turkish as the default locale, "MEXICO" still gives "mexico". The test restores the default locale afterwards. Tests do not run in parallel, so this affects no other test.

**`util/ScoresTest.java`**
- `requireNotNegative`: accepts 0, 1 and `Integer.MAX_VALUE`; rejects -1 and `Integer.MIN_VALUE`, with the full message for home and away.

## Existing tests

`ScoreboardTest` stays as it is. Its name and score tests overlap a little with the new ones, but they show that the scoreboard really calls these checks.

## Verification

Run `mvn verify` with `JAVA_HOME` set to JDK 25. The 97 existing tests and all new ones must pass, with none skipped and the format check green.

To show that the new tests can fail, run them in the scratchpad against copies of the three classes with a deliberate mistake in each (for example `score <= 0`, or `toLowerCase()` without a locale). The repository's `src/main` is not touched.
