# Replace the "Home" and "Away" strings with a Side enum

## Context

`Scoreboard` passes the strings `"Home"` and `"Away"` to its validation methods, only to name the side in error messages. You asked for an enum instead, so that the compiler rejects a mistyped side. "Update the score" is finished but not committed; this is a pure refactoring on top of it, with no change in behaviour.

## Change

Only `src/main/java/org/worldcup/scoreboard/Scoreboard.java` changes:

- Add a private nested enum next to `LiveMatch`. It is private because only `Scoreboard` uses it, so the public API stays the same:

  ```java
  /** The side a team plays on, as named in error messages. */
  private enum Side {
      HOME("Home"),
      AWAY("Away");

      private final String label;

      Side(String label) {
          this.label = label;
      }
  }
  ```

- `cleanName(String team, Side side)` and `requireNotNegative(int score, Side side)` take the enum and use `side.label` in their messages. The text stays the same, for example "Home score is negative: -1".
- The six calls in `startMatch` and `updateScore` pass `Side.HOME` or `Side.AWAY`.

No new scenario or test is needed: `ScoreboardTest` already checks the exact messages for both sides. No docs mention these strings.

All scenarios pass, so the ATDD hook will ask you to confirm each `src/main` edit as a pure refactoring. I will make the change in as few edits as possible.

## Verification

```shell
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn clean verify
```

All 66 tests and the format check must pass with the tests unchanged.
