# ADR-0020 — Branch and commit discipline

> **Status:** Partly superseded — rules 2 and 5 (PR-only merge) replaced by ADR-0022 on 2026-12-09; rules 1, 3, 4 remain in force · **Date:** 2026-12-08
> **Deciders:** Project owner · **Supersedes:** none · **Superseded by:** [ADR-0022](ADR-0022-direct-merge-to-main.md) (rules 2 and 5)
> **Affects:** `AGENTS.md` §11, `docs/agent/EXECUTION_RULES.md` §5, `docs/quality/DEFINITION_OF_DONE.md` §2

## Context

The repository needs a predictable contribution flow, readable history, and changes that can be reverted without leaving tests or documentation inconsistent. A one-file-per-commit rule would split a working feature into broken pieces; a single large commit would make independent work hard to review and roll back.

## Options considered

| Option | Pros | Cons | Chosen? |
|---|---|---|---|
| Direct commits on `main` | Few steps | No review boundary; rollback and release risk | No |
| Long-lived `develop` plus release branches | Familiar to some teams | Drift and merge overhead for this small, continuously integrated project | No |
| Short-lived topic branches and task-sized pull requests | Clear review and CI boundary; independent changes can be reverted | Requires a pull request for each task | Yes |

## Decision

1. Branch from the latest `main` for each task or tightly coupled outcome. Use `feat/<phase>-<scope>-<task>`, `fix/<phase>-<scope>-<task>`, `docs/<scope>`, or `chore/<scope>` names.
2. Never commit or push directly to `main`. Merge only through a reviewed pull request with required CI checks green. Do not use a long-lived `develop` branch; never force-push a shared branch.
3. Each commit is one logical, independently reviewable rollback unit. Keep implementation, tests, and required documentation together when they form one outcome. Split unrelated outcomes; do not split a coherent change merely by file.
4. Use commit messages in the form `<phase>/<service>: <imperative summary> (<BR, endpoint, or task id>)`.
5. Keep a pull request to one task or tightly coupled outcome. Squash-merge that coherent outcome to keep `main` linear and easy to revert. Create separate PRs for outcomes that need independent rollback.

## Consequences

- **Positive:** reviewers can identify the behavior and evidence for each change; a revert removes a complete outcome, including its tests and docs.
- **Negative:** unrelated work must wait in separate PRs, and each task incurs review/CI overhead.
- **Neutral:** one logical change may touch many files; the unit of a commit is behavior, not file count.
- **Reversibility:** the policy can be superseded by a later ADR; existing commits remain unchanged.

## Compliance

`AGENTS.md` §11 and `docs/agent/EXECUTION_RULES.md` §5 define the branch and commit rules. `docs/quality/DEFINITION_OF_DONE.md` L1 checks commit scope, message, and PR status. Reviewers verify the base branch, scope, and green required checks.

## Notes

Recorded in the ADR index. This policy does not change the existing phase/service commit-message prefix.
