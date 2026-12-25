# Update the AI usage summary in AI.md

## Context

You ran `/ai-summary`. The current summary stops before the garbage collector investigation, the pull requests, the code review and the team name fix. I read all of `AI.md` and every linked plan. This replaces the earlier plan, whose team name fix is complete but uncommitted.

## Change

In `AI.md`, replace only the text between `<!-- ai-summary:start -->` and `<!-- ai-summary:end -->`. Both markers stay. The new text:

> Claude Code with the Claude Opus 5.6 model is the only AI tool recorded in this log. It set up the project (Maven, Cucumber, `CLAUDE.md`, git, and hooks that keep this log, enforce scenario-first development, format Java code and run `mvn verify`), wrote the planning documents and `README.md`, and built the first operation, "Start a new match", with its tests and benchmarks; the other operations are planned but not built. The user set the ATDD/BDD approach, the stack and the formatter, approved a plan before most changes, and made the main product decisions, often by accepting Claude's recommendation: teams identify a match, a score update sends both totals and may lower them, the library is thread-safe, and the additional operation finds a team's live match. They also limited the first scenario to a failing test before allowing the code, required support for thousands of live matches with benchmarks up to a million, and asked why the largest summary was so slow and whether other garbage collectors behave the same; Claude's measurements pointed to memory layout after garbage collection rather than the algorithm, so the code was left unchanged. A code review that the user started with Claude Code found two faults in how team names were compared and cleaned, and the user had both fixed. Claude reported that each new scenario for these fixes failed first, that all Cucumber and JUnit tests and the format check then passed, and that one earlier JUnit test would not notice a missing lock; the log does not record a manual code review or test run by the user. Several things changed along the way: matches moved from a list to a map by team name and then to a map with a sorted set, after measurements contradicted Claude's first recommendation, and a benchmark showed that the first version of the name fix slowed down starting a match, so Claude reduced the repeated work, although starts remain slower than before the fix. Sorting by total score is already in the code but not tested yet, because scores cannot be updated.

Nothing else in `AI.md` changes, and nothing is committed.

## Verification

- Compare `AI.md` before and after the edit: only the text between the markers differs, and both markers are still there.
- No Maven run is needed, because `src` and `pom.xml` do not change.
- Show you the summary and ask you to check it, including whether you used other AI tools or did your own review.
