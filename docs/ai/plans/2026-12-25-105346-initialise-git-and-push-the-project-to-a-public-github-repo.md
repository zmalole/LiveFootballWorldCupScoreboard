# Initialise git and push the project to a public GitHub repo on develop

## Context

The project isn't under version control yet, and the coding task requires a git repository. The setup work so far (hooks, `CLAUDE.md`, `pom.xml`, Cucumber runner, `AI.md`, docs) should be committed on `develop` and pushed to `origin`. No remote exists, so you chose to create a new **public** repo and to include the task PDF.

## Points to know before approving

- **Public straight away:** the push publishes the company's task PDF, `AI.md` (your full prompt history) and the saved plans. I read `AI.md`, and a pattern search of the project's text files found no email addresses or real keys. The PDF's contents were not checked.
- **Your email becomes public:** commits use your global git identity, `Oleh Malyi <oleh.malyi1@gmail.com>`. If you'd rather hide it, say so and I'll use your GitHub noreply address for this repo.
- **Default branch:** `develop` will be the only branch, so GitHub makes it the default. No `main` is created.

## Steps

1. Add `.DS_Store` to `.gitignore` (macOS Finder files; five exist in the project). This is the only file edit.
2. `git init -b develop`
3. `git add -A`, then check the staged list: no `target/`, `.claude/hooks/.state/`, `__pycache__/` or `.DS_Store`; the PDF is included.
4. Commit everything as one commit: `Set up project: Maven, Cucumber, Claude Code hooks and docs`, with the `Co-Authored-By: Claude Code <noreply@anthropic.com>` line.
5. `gh repo create zmalole/LiveFootballWorldCupScoreboard --public --source=. --remote=origin` (HTTPS, using the existing `gh` login)
6. `git push -u origin develop`. If git can't find credentials, pass `gh` as the credential helper for this one command rather than changing the global git config.

## Verification

- `git status -sb` shows `develop...origin/develop`
- `git ls-remote origin develop` matches `git rev-parse HEAD`
- `gh repo view --json url,visibility,defaultBranchRef` shows public and `develop`

## Afterwards

The logging hook adds this prompt's entry to `AI.md` and saves this plan in `docs/ai/plans/`. The `AI.md` entry is finished only when the turn ends, after the push, so expect a small uncommitted change. It can go into the next commit.
