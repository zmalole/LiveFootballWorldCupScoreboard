# Bring the AI usage summary in AI.md up to date

## Context

You ran `/ai-summary`. The current summary stops at the first team name fix. It does not cover the two later code reviews, "Update the score" or the refactorings, and it still says that scores cannot be updated. I read all of `AI.md` and every linked plan. This replaces the earlier plan (the `Scoreboard` interface), which is complete but uncommitted.

## Change

In `AI.md`, replace only the text between `<!-- ai-summary:start -->` and `<!-- ai-summary:end -->`. Both markers stay. The new text:

> Claude Code with the Claude Opus 5.6 model is the only AI tool recorded in this log. It set up the project (Maven, Cucumber, `CLAUDE.md`, git, and hooks that keep this log, enforce scenario-first development, format Java code and run `mvn verify`), wrote the planning documents and `README.md`, and built "Start a new match" and "Update the score" with their tests, plus benchmarks for starting matches and reading the summary; finishing a match, the ordered summary and finding a team's match are planned but not finished. The user set the ATDD/BDD approach, the stack and the formatter, approved a plan before most changes, and made the main product decisions, often by accepting Claude's recommendation: teams identify a match, a score update sends both totals and may lower them, the library is thread-safe, and the additional operation finds a team's live match. They also limited the first scenario to a failing test before allowing the code, required support for thousands of live matches, asked for benchmarks up to a million and questioned the slowest result, which Claude's measurements traced to memory layout after garbage collection rather than the algorithm. After "Update the score" was built, the user directed its refactoring step by step: an enum for the home and away sides, separate files for the helper types and methods, nested `model` and `util` packages, and a `Scoreboard` interface implemented by `InMemoryScoreboard`. The user started three code reviews with Claude Code: the first found two faults in how team names were compared and cleaned, which the user had fixed; the second found three rarer gaps in the same code, which are still open; and the third, run before most of the refactoring, reported no important findings. Claude reported that all Cucumber and JUnit tests and the format check passed after each code change, and that some scenarios passed at once because earlier code already covered them; the log does not record a manual code review or test run by the user, and updating a score has not been benchmarked. Along the way, match storage moved from a list to a map by team name and then to a map with a sorted set, after measurements contradicted Claude's first recommendation, and the first version of the name fix was reworked because a benchmark showed that it slowed down starting a match.

Nothing else in `AI.md` changes, and nothing is committed.

## Verification

- Compare `AI.md` before and after the edit: only the text between the markers differs, and both markers are still there.
- No Maven run is needed, because `src` and `pom.xml` do not change.
- Show you the summary and ask you to check it, including whether you used other AI tools or did your own review.
