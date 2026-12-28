# Simplify `TeamNames`

## Context

`TeamNames` handles non-breaking spaces, accents stored as two characters, and "İ". This makes it long, and the last benchmark showed that starting a match became about 20 to 50% slower when this was added. We now assume that team names contain only English letters (and ordinary spaces, as in "South Korea"), so this handling can go.

**Can `cleanName` just use `strip()`?** Yes. The null/blank check stays, because missing and blank names must still be rejected. The only difference is that `strip()` and `isBlank()` do not treat non-breaking spaces as spaces, which the assumption allows.

## Code

`src/main/java/org/worldcup/scoreboard/util/TeamNames.java`: remove `isSpace` and the `Normalizer` import, and reduce the methods to:

```java
public static String cleanName(String team, Side side) {
    if (team == null || team.isBlank()) {
        throw new IllegalArgumentException(side.label() + " team name is missing or blank");
    }
    return team.strip();
}

/** Two names with the same key mean the same team. Names are assumed to contain only English letters. */
public static String key(String team) {
    return team.toLowerCase(Locale.ROOT);
}
```

`Locale.ROOT` is needed: on a computer with Turkish settings, plain `toLowerCase()` turns "I" into "ı". `InMemoryScoreboard` does not change.

The assumption is documented, **not enforced**: "Türkiye" is still accepted, but some spellings of it, such as "TÜRKİYE", will count as a different team. A name of only non-breaking spaces will no longer be rejected.

## Scenarios and steps

In `src/test/resources/features/`:

- **`start-new-match.feature`**: remove the non-breaking space scenario, the `\u00A0`, `\u2007` and `\u202F` rows, the "Türkiye" row in "against itself", and the outline "recognised in another spelling". Case and outer spaces stay covered by the " MEXICO " and "canada" rows.
- **`update-score.feature`, `finish-match.feature`**: remove the `\u00A0` rows. Keep the "another spelling" outlines, but use "Mexico" and "Canada" with different case and outer spaces. Remove the comments about combining characters.

In `ScoreboardSteps.java`: remove `CHARACTER_CODE` and the `\u` decoding from `team(...)`, as nothing uses them any more.

## Documentation

- **`README.md`**: change the team name assumption to: only English letters and spaces, not checked; outer spaces are removed; case is ignored.
- **`docs/prd/start-new-match.md`**: change the shared rule in the same way, and remove the two checklist lines for deleted scenarios.
- **`docs/prd/update-score.md`, `docs/prd/finish-match.md`**: remove "how accented letters are stored" from the checklist.
- **`docs/prd/performance-test.md` and the README table**: add the new benchmark results. Keep the earlier results as history.

## Order

1. Change the scenarios and steps, then run `mvn test`. All should pass, because this only removes requirements, so there is no red step.
2. Change `TeamNames`. The ATDD hook will ask you to confirm, because every scenario passes. This is expected.
3. Update the documentation.

## Verification

Use JDK 25 for `JAVA_HOME`.

- `mvn verify` passes with no undefined, pending or skipped steps.
- `mvn test-compile exec:exec` (about three minutes) shows whether starting a match became faster. Record the real numbers, even if the gain is small.
- A search for `Normalizer`, `isSpace`, `u00A0` and `Türkiye` in `src` and `README.md` finds nothing.
