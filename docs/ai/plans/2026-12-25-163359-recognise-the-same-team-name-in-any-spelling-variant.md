# Recognise the same team name in any spelling variant

## Context

The review of PR #5 found two ways to get one team into two live matches, or to start a match with an invisible name. Both are in `src/main/java/org/worldcup/scoreboard/Scoreboard.java`:

1. `key()` uses `toLowerCase(Locale.ROOT)`. "Türkiye" and "TÜRKİYE" get different keys, and so do "Curaçao" with a single `ç` and with `c` plus a combining cedilla.
2. `cleanName()` uses `isBlank()` and `strip()`, which ignore non-breaking spaces (U+00A0, U+2007, U+202F).

Outcome: these variants count as the same team or as blank, as the documented rules already promise.

## Branch

Create `fix/team-name-comparison` from `origin/develop` (the head of PR #5). The current branch has the same content, so the uncommitted `AI.md` log carries over. Nothing is committed or pushed until you ask.

## Steps

Run Maven with `JAVA_HOME` set to Corretto 25. Work on one scenario at a time, with a real red before each `src/main` edit.

### 1. Test support

In `ScoreboardSteps.java`, the `team` parameter type also decodes `\uXXXX`, so invisible characters are readable in the feature file. `iStartAMatch` changes from `{string}` to `{team}`. A comment in the feature file explains the notation.

### 2. Case and accents

Add to `start-new-match.feature`:

```gherkin
Scenario Outline: A team that is already playing is recognised in another spelling of its name
  Given an empty scoreboard
  And a match in progress between home team "Türkiye" and away team "Curaçao"
  When I try to start a match between home team <home team> and away team "Spain"
  Then the match is rejected as a conflict
  And the scoreboard shows "Türkiye" 0 - 0 "Curaçao"

  Examples:
    | home team            |
    | "TÜRKİYE"            |
    | "TÜRKI\u0307YE"      |
    | "Curac\u0327ao"      |
    | "CURAC\u0327AO"      |
```

Also add `"Türkiye"` against `"TÜRKİYE"` to the existing "team against itself" outline.

Green: `key()` normalises to NFC (`java.text.Normalizer`), then folds each code point with `Character.toLowerCase(Character.toUpperCase(c))`, the same rule as `equalsIgnoreCase`. Normalising first matters, because it joins `I` + dot into `İ`, which then folds to `i`. The key is only for comparison: a match still shows the name as given.

### 3. Non-breaking spaces

One behaviour at a time:

- **Blank names:** add rows for `"\u00A0"`, `"\u2007"` and `"\u202F"` to the "missing or blank" outline, including one as the away team.
- **Outer spaces:** add a scenario that starts `"\u00A0Mexico\u202F"` against `"\u2007Canada "` and expects "Mexico" 0 - 0 "Canada".

Green: a small private trim helper in `Scoreboard` removes outer characters for which `Character.isWhitespace` or `Character.isSpaceChar` is true. `cleanName()` trims first and rejects an empty result. Inner spaces stay unchanged.

### 4. Documentation

- `README.md` (assumptions) and `docs/prd/start-new-match.md` (shared rules, scenario list): outer spaces include non-breaking ones, and comparison ignores case and how accents are encoded.
- `key()` now does more work, so rerun the benchmark (about 3 minutes). If start times changed noticeably, update them in `README.md` and `docs/prd/performance-test.md`.

## Not covered

- Different letters stay different: "Turkiye" is not "Türkiye", and "ß" is not "SS".
- Dotless `ı` matches `i`, as in `equalsIgnoreCase`.
- Zero-width characters are not spaces in Unicode and are not removed.

## Verification

- Each new scenario fails before its fix because the match is accepted or shown wrongly, not because of an undefined step.
- `mvn verify` passes with no undefined, pending or skipped steps, including the existing JUnit and concurrency tests.
- `mvn test-compile exec:exec` gives the new start times.
