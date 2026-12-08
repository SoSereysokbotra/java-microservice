# Handoff

> **Status:** LIVE — rewritten at the end of every session. This is the current resumable snapshot.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS` — P0-T10 complete; workspace import committed on `chore/khmercraft-workspace-import` (S014, 2026-12-08) |
| Last completed task | P0-T10: PostgreSQL service schemas/roles and schema isolation test; source workspace import committed |
| Next exact action | Open [the workspace import PR](https://github.com/SoSereysokbotra/java-microservice/pull/new/chore/khmercraft-workspace-import) to `main`; after merge, implement P0-T11 in `platform-services/discovery-server` and `platform-services/config-server`. |

## 2. Verification status

| Command | Actual result |
|---|---|
| `git ls-remote --heads https://github.com/SoSereysokbotra/java-microservice.git` | Succeeded before init; remote had no branches |
| `git diff --cached --check` | Exit 0 before the README initial commit |
| `git push -u origin main` | Exit 0; pushed commit `98b3e83`, tracking configured |
| `git push -u origin docs/git-workflow` | Exit 0; pushed commits `a374711` and `aa9f56b`, tracking configured; GitHub printed a PR creation URL |
| `git diff --cached --check` before policy commits | Exit 0 |
| `git status --short --branch` | `docs/git-workflow...origin/docs/git-workflow`; source workspace is untracked by the supplied README-only bootstrap |
| P0 verification | Last full reactor: 158 tests (136 unit + 22 integration), 0 failures/errors/skips; P0-T11 remains next after the policy branch is merged |
| `git diff --cached --check` before workspace import commits | Exit 0 after correcting one trailing space in `EVENT_AND_SAGA_DESIGN.md` |
| `git check-ignore -q deploy/compose/.env` | Exit 0; local compose credentials remain ignored |
| `git push -u origin chore/khmercraft-workspace-import` | Exit 0; branch tracks `origin/chore/khmercraft-workspace-import`; GitHub printed the PR URL above |

## 3. Files touched

| Path | Purpose |
|---|---|
| `README.md` | Preserved existing KhmerCraft title/content; included in initial repository commit |
| `.gitignore` | Committed separately to ignore build artifacts and local secrets |
| `AGENTS.md` | Add branch, atomic commit, and pull request policy to §11 |
| `docs/agent/EXECUTION_RULES.md` | Define branch naming, commit scope/message, and merge rules |
| `docs/quality/DEFINITION_OF_DONE.md` | Add commit and PR checks to L1 |
| `docs/decisions/ADR-INDEX.md` | Register ADR-0020 |
| `docs/decisions/ADR-0020-branch-and-commit-discipline.md` | Record the accepted workflow decision |
| `docs/agent/PROGRESS.md` | Record S014 workspace import while preserving P0 state |
| `docs/agent/SESSION_LOG.md` | Append S014 with documents read and Git evidence |
| `docs/agent/HANDOFF.md` | Rewrite this handoff snapshot |

## 4. Open decisions

Q-34 (schema/role identifiers) and Q-35 (four-connection role cap) remain open with defaults applied. Q-33 is answered (`pgsty/minio`). None blocks P0-T11.

## 5. Known broken / partial

- GitHub `main` still contains only the README bootstrap. The complete workspace import is committed locally on `chore/khmercraft-workspace-import`; push it and open a PR to `main`.
- The import branch includes `docs/git-workflow` as an ancestor, so its PR will also carry ADR-0020 and the repository rules. The standalone policy branch remains pushed.
- P0 G0 remains open: application JSON log output in a running service, CI/image path, end-to-end trace, alert firing, timed rollback, and gateway rate-limit evidence are still outstanding.
- Existing tracked debt remains: traceability is not feature-verified (TD-001); gateway same-origin CSRF is P0-T12 work (TD-009); AsyncAPI schemas and producer tests remain TD-010.
- No known build or test failure.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md` | Normative specification; change only through the documented decision process |
| `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative engineering instructions; follow ADR-0020 for further policy changes |
| `docs/architecture/*`, `docs/decisions/ADR-*` | Accepted architecture decisions; use their decision process for changes |
| `docs/quality/*` | Engineering Lead-owned quality gates; do not change beyond this explicit workflow policy request |
| P0-T12 through P0-T17 and all later-phase service modules | Later tasks; do not pre-build them |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Java | Default PATH has Java 11; use JDK 24 at `C:\Program Files\Java\jdk-24` (builds with Java release 21) |
| Maven | `mvnw.cmd`; Maven wrapper distribution cached under `%TEMP%\khmercraft-maven-cache` |
| Git | Current branch `chore/khmercraft-workspace-import`; commit identity configured; push pending at handoff snapshot |
| Docker | Docker Desktop 29.5.2 / API 1.54 reachable; Testcontainers cleanup completed |
| Compose stack | Running as project `khmercraft`: Postgres :5432, Redis :6379, RabbitMQ :5672/:15672, Mailpit :1025/:8025, MinIO :9000/:9001; healthy, loopback only |
| Compose credentials | Distinct role passwords and infrastructure credentials are in ignored `deploy/compose/.env`; never put values in tracked files or logs |
| Local fixtures | No seed credentials used; follow spec §22.3 for local seed accounts |
