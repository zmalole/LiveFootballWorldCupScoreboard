# Add the ATDD/BDD approach to CLAUDE.md

## Context

Implementation has not started: there is no `pom.xml` or source code yet. Before "Start a new match" is built, CLAUDE.md should state the required way of working, so every feature starts from given-when-then acceptance scenarios. Stack: Java, Cucumber, Maven.

## Change

Only `CLAUDE.md` is edited. Keep "Current work" as is and add these sections after it:

```markdown
## Stack

Java, Maven, Cucumber. The deliverable is a plain library: no UI, REST API or database.

## Development approach: ATDD/BDD

Every behaviour change starts with an acceptance scenario. Do not write production code without a failing scenario that requires it.

1. **Specify**: write the scenarios in `src/test/resources/features/<feature-name>.feature`, covering the main path, edge cases and rejected input. When the PRD leaves a question open, choose an answer, express it as a scenario and record the assumption in `README.md`.
2. **Red**: add the step definitions, run the scenario and check that it fails because the behaviour is missing, not because of a compile error or an undefined step.
3. **Green**: write the simplest production code that makes it pass.
4. **Refactor**: clean up with all scenarios passing.

Work on one scenario at a time. A feature is done when `mvn verify` passes with no undefined, pending or skipped steps.

### Writing scenarios

- Use Given-When-Then: Given is the starting state, When is a single action, Then is the observable outcome.
- Use domain language (match, home team, away team, score, summary), never class or method names.
- One behaviour per scenario. Use `Scenario Outline` when only the data varies.
- Step definitions stay thin and use only the library's public API.

Example of the style:

    Scenario: A new match starts at 0 - 0
      Given an empty scoreboard
      When I start a match between home team "Mexico" and away team "Canada"
      Then the scoreboard shows "Mexico" 0 - 0 "Canada"
```

## Not included

- `pom.xml`, Cucumber dependencies and feature files: these belong to the "Start a new match" work.
- A Java version: not specified, so CLAUDE.md does not pin one. JDK 25 is installed locally.

`mvn` is not on the shell's PATH, so Maven must be installed or made available before the first scenario can run.

## Verification

Re-read `CLAUDE.md`: "Current work" is unchanged, the new sections are present and the Markdown renders correctly. There is no code to run.
