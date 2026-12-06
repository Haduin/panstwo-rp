# Issue tracker: GitHub

Since 2026-12-06 new issues and specs for this repo live as GitHub issues in `Haduin/panstwo-rp`. Use the `gh` CLI for all operations (`gh` 2.45 here: no `--parent`, use the API calls below).

Older work stays in `.scratch/<feature-slug>/` as history (spec `.scratch/poc-ustawy-budzet-2026/spec.md`, tickets `issues/01…13`). Don't create new files there; a new ticket for that spec is a GitHub issue that links to the spec file.

## Conventions

- **Create an issue**: `gh issue create --title "..." --label ready-for-agent --body-file -` with a heredoc. Body in Polish, same shape as the old tickets: `**What to build:**`, `**Blocked by:**`, checklist.
- **Read an issue**: `gh issue view <number> --json number,title,body,labels,comments`.
- **List issues**: `gh issue list --state open --json number,title,labels --jq '.[] | {number, title, labels: [.labels[].name]}'` with `--label` / `--state` filters.
- **Sub-issue of a parent (spec)**: `gh api --method POST repos/Haduin/panstwo-rp/issues/<parent>/sub_issues -F sub_issue_id=<child-db-id>`; without it put `Part of #<parent>` at the top of the child body.
- **Comment**: `gh issue comment <number> --body "..."`
- **Labels**: `gh issue edit <number> --add-label "..."` / `--remove-label "..."` (roles in `triage-labels.md`).
- **Close**: through the PR (`Closes #<number>` in its body), or `gh issue close <number> --comment "..."`.

## Blocking

GitHub's native issue dependencies: `gh api --method POST repos/Haduin/panstwo-rp/issues/<child>/dependencies/blocked_by -F issue_id=<blocker-db-id>`, where `<blocker-db-id>` is `gh api repos/Haduin/panstwo-rp/issues/<n> --jq .id`. Also write `**Blocked by:** #<n>, #<n>` in the body. A ticket is unblocked when every blocker is closed (or its PR merged).

## Branches and PRs

Every implementation issue gets its own feature branch named after the issue: `feature/<issue-number>-<slug>` (e.g. `feature/15-graf-przebiegu-z-rozgalezieniami`), cut from `main`, or from the blocking issue's branch when that PR is not merged yet (stacked PR, base = that branch). Never commit ticket work to `main` directly. The PR body says `Closes #<issue-number>`.

## Pull requests as a triage surface

**PRs as a request surface: no.**

## When a skill says "publish to the issue tracker"

Create a GitHub issue.

## When a skill says "fetch the relevant ticket"

Read it as in **Read an issue** above. A number from `01` to `13` with no `#` means the old file in `.scratch/poc-ustawy-budzet-2026/issues/`.

## Wayfinding operations

Used by `/wayfinder`. The **map** is a single issue labelled `wayfinder:map`; child tickets are sub-issues labelled `wayfinder:<type>` (`research`/`prototype`/`grilling`/`task`). Blocking as above. Claim: `gh issue edit <n> --add-assignee @me`. Resolve: comment the answer, close, add a pointer to the map's Decisions-so-far.
