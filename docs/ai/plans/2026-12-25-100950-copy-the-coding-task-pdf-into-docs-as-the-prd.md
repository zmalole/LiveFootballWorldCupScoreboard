# Copy the coding task PDF into docs as the PRD

## Context
The coding task PDF will serve as the project's PRD, so it should live in the project. `docs/` already exists and contains no PDF, so nothing is overwritten.

## Step
Copy the file, keeping its original name and leaving the original in Downloads:

```sh
cp -n ~/Downloads/"ODDS and Data - JAVA Coding Task.pdf" docs/
```

New file: `docs/ODDS and Data - JAVA Coding Task.pdf`. No other files change.

## Verification
Run `cmp` on source and copy to confirm they are identical (258441 bytes).
