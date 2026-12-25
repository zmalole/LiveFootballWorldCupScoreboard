# Plan the five scoreboard operations in docs/prd

## Context

The PRD lists four core operations plus one of our choice, and deliberately leaves questions open. Only `docs/prd/start-new-match.md` exists, as a placeholder. This task writes one planning document per operation, so each can later be built scenario by scenario. It changes documentation only: no Java, `.feature` files or README.

## Decisions

Chosen by the user:

- A match is identified by **home team + away team**.
- A score update sends **both totals**. A decrease is allowed (VAR correction), a negative value is not.
- The additional operation is **find a team's live match**.
- The library is **thread-safe**.

Proposed defaults, to confirm by approving this plan:

- A team can be in only one live match at a time, whether home or away.
- Team names must not be missing or blank. Outer spaces are removed and comparison ignores case. The name is shown as given when the match started.
- Names are not checked against a list of World Cup teams.
- Home and away order matters: "Canada - Mexico" does not identify "Mexico - Canada".
- Invalid input throws `IllegalArgumentException`. A conflict with the current state (team already playing, match not in progress) throws `IllegalStateException`. A rejected call changes nothing.
- "Most recently started" uses a start counter, not a clock, so two matches can never tie.
- Finished matches are not kept.

## Files, written in this order

Each file keeps the placeholder's header (title, `Source:`, `Status: not started`) and adds: **Behaviour**, **API** (a sketch), **Decisions** (with reasons), **Scenarios** (a checklist to tick off during implementation) and **Depends on**.

### 1. `docs/prd/start-new-match.md` (update)

API: `void startMatch(String homeTeam, String awayTeam)`

- [ ] A new match starts at 0 - 0
- [ ] Several matches can be in progress at once
- [ ] Spaces around team names are removed
- [ ] Rejected: missing or blank home or away name (outline)
- [ ] Rejected: a team playing itself, including different case
- [ ] Rejected: a team already in a live match, as home or away (outline)
- [ ] Matches started at the same time from several threads all appear
- [ ] When the same match is started from several threads, exactly one start succeeds

Its scenarios need to read the board, so this operation also introduces a minimal `getSummary()` with no ordering promise.

### 2. `docs/prd/update-score.md` (new)

API: `void updateScore(String homeTeam, String awayTeam, int homeScore, int awayScore)`

- [ ] The score changes to the given totals
- [ ] Only the named match changes
- [ ] The score can be lowered after a correction
- [ ] Team names match regardless of case and outer spaces
- [ ] Rejected: negative home or away score, and the old score stays (outline)
- [ ] Rejected: match not in progress, including home and away swapped

Depends on: start.

### 3. `docs/prd/finish-match.md` (new)

API: `void finishMatch(String homeTeam, String awayTeam)`

- [ ] A finished match leaves the scoreboard
- [ ] Other matches stay unchanged
- [ ] Both teams can start a new match afterwards, at 0 - 0
- [ ] Rejected: match never started, or already finished (outline)
- [ ] Rejected: updating the score of a finished match

Depends on: start, update.

### 4. `docs/prd/get-summary.md` (new)

API: `List<Match> getSummary()`, where `Match` is an immutable record of home team, away team, home score and away score

- [ ] An empty scoreboard gives an empty summary
- [ ] Matches are ordered by total score, highest first
- [ ] With equal totals, the most recently started match comes first
- [ ] Updating a score does not make a match "more recent"
- [ ] A match finished and started again counts as newly started
- [ ] The PRD example gives exactly the expected order
- [ ] A summary already taken does not change after later updates

Decision: sort on each call. A World Cup has few live matches, so a permanently sorted structure is not worth the complexity.

Depends on: start, update, finish. Replaces the minimal summary from step 1.

### 5. `docs/prd/find-team-match.md` (new)

API: `Optional<Match> findMatch(String team)`

- [ ] Finds the match when the team plays at home or away (outline)
- [ ] Shows the current score
- [ ] Ignores case and outer spaces
- [ ] Finds nothing when the team is not playing
- [ ] Finds nothing after the match is finished
- [ ] Rejected: missing or blank team name

Why this feature: following one team is a common need, and the one-live-match rule guarantees a single answer. It is read-only and needs no new state. The document also records the PRD's conditions: explain the feature and the choice in `README.md`, and introduce it in its own git commit.

Depends on: start, update, finish.

## Not part of this task

- `CLAUDE.md` already points to "Start a new match" as current work, which stays correct.
- `README.md` does not exist yet. As `CLAUDE.md` requires, assumptions go there when their scenarios are written.
- No commit unless you ask.

## Verification

- Read all five files against PRD page 4: every operation, both ordering rules and the example are covered.
- Check that shared rules (names, exceptions, one live match per team) read the same in every file.
- `git status` shows changes only in `docs/prd`, plus the files the AI log hook writes. No Maven run is needed, as `src` and `pom.xml` do not change.
