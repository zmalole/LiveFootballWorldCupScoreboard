# Create a protected default main branch on GitHub

## Context

`origin` (`zmalole/LiveFootballWorldCupScoreboard`, public) has only `develop`, which is therefore the default branch. You want a `main` branch that is the default and is protected. You chose: changes reach `main` only through a pull request, with no approval required, and the rule applies to you as admin too.

No project files change, and you stay on `develop` locally.

## Steps

1. Create `main` on origin from the current `develop` commit (`7a40d7d`):
   `git push origin 7a40d7d:refs/heads/main`, using the `gh` login as a one-command credential helper, as in the last push.
2. Make it the default: `gh repo edit zmalole/LiveFootballWorldCupScoreboard --default-branch main`
3. Protect it: `gh api -X PUT repos/zmalole/LiveFootballWorldCupScoreboard/branches/main/protection` with:
   - `required_pull_request_reviews.required_approving_review_count: 0` (PR required, no approval)
   - `enforce_admins: true`
   - `allow_force_pushes: false`, `allow_deletions: false`
   - `required_status_checks: null` (there is no CI yet), `restrictions: null`
4. Run `git fetch origin` and `git remote set-head origin main` so the local clone knows the new default.

## Good to know

- New pull requests will target `main` by default. Feature work merged into `develop` needs `develop` picked as the base.
- `develop` stays unprotected.
- The uncommitted `AI.md` change and the saved plan in `docs/ai/plans/` come from the logging hook. They are left uncommitted.

## Verification

- `git ls-remote origin`: `main` and `develop` both at `7a40d7d`, `HEAD` matches
- `gh repo view --json defaultBranchRef` shows `main`
- `gh api .../branches/main/protection` shows the settings above. I won't test with a real push to `main`.
