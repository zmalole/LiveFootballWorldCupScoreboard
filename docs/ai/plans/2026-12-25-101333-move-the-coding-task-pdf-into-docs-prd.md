# Move the coding task PDF into docs/prd

## Context

The coding task PDF serves as the project's PRD. It currently sits directly in `docs/`; you asked for it to live in `docs/prd/`, which doesn't exist yet.

## Change

From the project root:

```sh
mkdir -p docs/prd
mv -n "docs/ODDS and Data - JAVA Coding Task.pdf" docs/prd/
```

The old path is mentioned only in `AI.md` and in a saved plan under `docs/ai/plans/`. Both are historical logs, so they stay unchanged.

## Verification

`ls -l docs docs/prd` shows the PDF (258441 bytes) only in `docs/prd/`.
