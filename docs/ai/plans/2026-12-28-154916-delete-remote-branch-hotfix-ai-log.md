# Delete remote branch `hotfix/ai-log`

## Context
You asked to delete the remote branch `hotfix/ai-log`. Its work is finished: on GitHub, both `develop` and `main` already contain its tip, `c2c2650` (0 commits ahead of either). No open pull request uses it, so no commits are lost.

## Step
Delete the branch only if it still points to the commit I checked:

```
git push --force-with-lease=hotfix/ai-log:c2c2650b1e2bb0d8bbf3ed549ff43f2794da223d origin --delete hotfix/ai-log
```

No files change. The local `hotfix/ai-log` branch and the uncommitted `AI.md` edit stay as they are.

## Verification
`git ls-remote --heads origin hotfix/ai-log` prints nothing.

## Undo
`git push origin c2c2650:refs/heads/hotfix/ai-log`
