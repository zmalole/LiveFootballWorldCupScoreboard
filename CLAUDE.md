# CLAUDE.md

## Current work

All five operations are built, and the final performance test is done. Read `docs/prd/ODDS and Data - JAVA Coding Task.pdf` before planning or changing related code. Latest work: `docs/prd/performance-test.md`

## Stack

Java, Maven, Cucumber. The deliverable is a plain library: no UI, REST API or database.

## Formatting

Java code uses Palantir Java Format, run by Spotless. A hook (`.claude/hooks/format_java.py`) formats it after each edit, and `mvn verify` fails on unformatted code. To format by hand, run `mvn spotless:apply`.

- The formatter deletes unused imports. Add an import in the same edit as its first use, or after it.
- The formatter crashes on JDK 27 with `NoSuchFieldError` ([issue](https://github.com/palantir/palantir-java-format/issues/1785)). Run Maven with `JAVA_HOME` pointing to JDK 25.

## Development approach: ATDD/BDD

Every behaviour change starts with an acceptance scenario. Do not write production code without a failing scenario that requires it.

1. **Specify**: write the scenarios in `src/test/resources/features/<feature-name>.feature`, covering the main path, edge cases and rejected input. When the PRD leaves a question open, choose an answer, express it as a scenario and record the assumption in `README.md`.
2. **Red**: add the step definitions, run the scenario and check that it fails because the behaviour is missing, not because of a compile error or an undefined step.
3. **Green**: write the simplest production code that makes it pass.
4. **Refactor**: clean up with all scenarios passing.

A hook (`.claude/hooks/atdd_guard.py`) enforces this: it blocks writes to `src/main` until the latest `mvn test` run contains a failing, pending or undefined scenario. For each scenario:

1. Write the scenario and run `mvn test`. It is reported as undefined, which unlocks `src/main`.
2. Add stubs for the missing API and the step definitions, then run again for the real red.
3. Implement and run again. Once everything passes, each further `src/main` edit asks the user to confirm that it is a pure refactoring.

If the hook blocks a write, do what its message says. Never work around it, for example by writing the file another way or editing the report.

Another hook (`.claude/hooks/verify_on_stop.py`) runs `mvn verify` when you finish, if `src` or `pom.xml` changed. If the result is red, it sends you back once per prompt. Fix the cause, or if red is intended (such as the red step), change nothing and tell the user what is red and why. Never work around this hook either.

Work on one scenario at a time. A feature is done when `mvn verify` passes with no undefined, pending or skipped steps.

### Writing scenarios

- Use Given-When-Then: Given is the starting state, When is a single action, Then is the observable outcome.
- Use domain language (match, home team, away team, score, summary), never class or method names.
- One behaviour per scenario. Use `Scenario Outline` when only the data varies.
- Step definitions stay thin and use only the library's public API.

Example of the style:

```gherkin
Scenario: A new match starts at 0 - 0
  Given an empty scoreboard
  When I start a match between home team "Mexico" and away team "Canada"
  Then the scoreboard shows "Mexico" 0 - 0 "Canada"
```
