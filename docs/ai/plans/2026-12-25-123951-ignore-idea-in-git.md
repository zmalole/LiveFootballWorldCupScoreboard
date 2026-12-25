# Ignore `.idea/` in git

## Context

IntelliJ IDEA's `.idea/` folder shows up as untracked and could be committed by accident. You asked for it to be added to `.gitignore`. The previous plan ("Start a new match") is complete, so this one replaces it.

## Change

Append to `.gitignore`, after the `.DS_Store` entry and in the file's comment style:

```
# IntelliJ IDEA project files
.idea/
```

`.idea/` is not tracked, so no `git rm --cached` is needed. The folder itself stays on disk.

## Verification

- `git check-ignore -v .idea/` names the new rule.
- `git status --short` no longer lists `.idea/`, and `.gitignore` is shown as modified.

Nothing is committed.
