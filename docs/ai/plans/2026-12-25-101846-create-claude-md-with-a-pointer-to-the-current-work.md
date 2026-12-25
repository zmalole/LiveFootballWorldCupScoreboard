# Create CLAUDE.md with a pointer to the current work

## Context

The project has no `CLAUDE.md`, so each new session starts without knowing which feature is in progress or where the requirements are. A short "Current work" section fixes that. The details stay in the linked files, because `CLAUDE.md` is loaded into every session.

The progress file that the example points to, `docs/prd/start-new-match.md`, doesn't exist yet. This plan creates a minimal one so the pointer works.

## Changes

### 1. New file: `CLAUDE.md` (project root)

```markdown
# CLAUDE.md

## Current work

Building feature 'Start a new match'. Read `docs/prd/ODDS and Data - JAVA Coding Task.pdf` before planning or changing related code. Progress: `docs/prd/start-new-match.md`
```

The paths are plain text, not `@` imports, so the files are read only when needed.

### 2. New file: `docs/prd/start-new-match.md`

```markdown
# Start a new match

Source: core operation 1 in `ODDS and Data - JAVA Coding Task.pdf`

Status: not started
```

It contains no design decisions; those come when the feature is planned.

## Verification

- Check that both paths named in `CLAUDE.md` exist.
- Start a new Claude Code session in the project and ask "What are we working on?". It should name the feature and both files.
