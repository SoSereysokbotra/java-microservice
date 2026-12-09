# ADR-0022 — Direct merge to `main` without a pull request

> **Status:** Accepted · **Date:** 2026-12-09
> **Deciders:** User (project owner) · **Supersedes:** ADR-0020 rules 2 and 5 (pull-request-only merge) · **Superseded by:** —
> **Affects:** `AGENTS.md` §11, `docs/agent/EXECUTION_RULES.md` §5, `docs/quality/DEFINITION_OF_DONE.md` §2, `docs/quality/QUALITY_GATES.md` §3, `docs/decisions/ADR-0020-branch-and-commit-discipline.md`

## Context

ADR-0020 required every change to reach `main` through a reviewed pull request with CI green. In practice the project has one human owner, and the agent's GitHub CLI is not authenticated, so every PR had to be opened and merged by hand in the browser (PR #3, P0-T14). The owner found this step costly and asked on 2026-12-09 for the agent to merge into `main` directly.

`git push` works through the owner's stored Git credentials; `.github/workflows/ci.yml` already runs on every push to `main`. The only CI job limited to pull requests is GitHub dependency review (`dependencies`, `if: github.event_name == 'pull_request'`).

## Options considered

| Option | Pros | Cons | Chosen? |
|---|---|---|---|
| Keep PR-only merge (ADR-0020) | CI and review block a bad change before it lands | Owner must open/merge every PR by hand, or authenticate `gh` | No |
| Direct commits on `main`, no topic branches | Fewest steps | Unfinished work lands on `main`; no rollback unit per task | No |
| Topic branches, merged locally into `main` and pushed by the agent | One step for the owner; one commit per task on `main`; CI still runs on `main` | CI runs after the change lands, not before; no dependency review; no second reviewer | Yes |

## Decision

1. Work still happens on a short-lived topic branch from the latest `main`, named as in ADR-0020 rule 1.
2. When a task is complete and the owner asks to merge, the agent squash-merges the topic branch into an up-to-date local `main` (`git merge --squash`), commits one message in the ADR-0020 rule 4 format, and pushes `main` directly. A pull request is optional, not required.
3. Before pushing `main`, the agent runs the strongest local verification available (`./mvnw -q verify`; if Docker is unavailable, `./mvnw -q -DskipITs test` plus `git diff --check`) and records the real result. It never pushes a change it knows fails.
4. After pushing, the agent checks the CI run for that `main` commit. A red `main` outranks all other work (`AGENTS.md` §11) and is fixed or reverted by the next commit.
5. Never force-push `main`, never rewrite its history, and never push to `main` a change that disables or weakens a quality gate.
6. ADR-0020 rules 1, 3 and 4 (branch naming, commit granularity, message format) remain in force.

## Consequences

- **Positive:** the owner no longer opens or merges PRs; `main` keeps one squash commit per task, so rollback is still one `git revert`.
- **Negative:** CI catches a failure only after it is on `main` (P0-T14's first push, `960bd13`, failed `git diff --check` — under this rule that failure would have reached `main`). GitHub dependency review no longer runs, because it is PR-only; dependency CVEs are only partly covered, by the Trivy image gate when a `main` push builds the reference image. There is no second reviewer.
- **Neutral:** PRs remain allowed when the owner wants review or when `gh` is authenticated.
- **Reversibility:** a later ADR can restore PR-only merge; enabling branch protection on `main` would also block direct pushes.

## Compliance

`AGENTS.md` §11, `docs/agent/EXECUTION_RULES.md` §5 and `docs/quality/DEFINITION_OF_DONE.md` L1 state the rule. The session log records, for each direct merge, the local verification result and the CI run of the pushed `main` commit.

## Notes

Requested by the owner on 2026-12-09 ("change the rule because it is easy for me"). The agent advised that PR-gated CI had caught a real defect on P0-T14; the owner chose direct merge.
