# Handoff

> **Status:** LIVE — rewritten at the end of every session. This is the current resumable snapshot.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS` — P0-T11 completed by Codex S015 (2026-12-08); working on `feat/p0-platform-services-t11` |
| Last completed task | P0-T11: standalone Eureka registry, Git-backed Config Server, config repository layout and integration coverage |
| Next exact action | Open [the P0-T11 PR](https://github.com/SoSereysokbotra/java-microservice/pull/new/feat/p0-platform-services-t11) to `main`; after merge, start P0-T12 in `platform-services/gateway`. |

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
| `git pull --ff-only origin main` | Exit 0; fast-forwarded local `main` to merged PR #1, `05ab9f8` |
| `mvnw.cmd -q verify` (baseline, JDK 24) | Exit 0; 158 tests, 0 failures/errors/skips |
| `mvnw.cmd -q -pl platform-services/discovery-server -am verify` | Exit 0; discovery health and Eureka registry integration test passed |
| `mvnw.cmd -q -pl platform-services/config-server -am verify` | Exit 0; Config Server Git retrieval and health integration test passed |
| `mvnw.cmd -q verify` (final, JDK 24) | Exit 0; 160 tests, 0 failures/errors/skips |

## 3. Files touched

| Path | Purpose |
|---|---|
| `platform-services/discovery-server/` | Standalone Eureka server with health/registry integration test |
| `platform-services/config-server/` | Git-backed Spring Cloud Config server with startup clone, health and configuration-retrieval integration test |
| `deploy/config-repo/README.md` | Document local/shared Git config layout and non-secret policy |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md` | Document ports, backend settings, health behavior and private-network boundary |
| `docs/decisions/open-questions.md` | Record Q-36 on local vs dedicated config repository topology |
| `docs/phases/PHASE-P0.md` | Mark P0-T11 complete with evidence |
| `docs/agent/PROGRESS.md` | Record S015, 65% P0 progress and next task |
| `docs/agent/SESSION_LOG.md` | Append S015 with documents read and verification evidence |
| `docs/agent/HANDOFF.md` | Rewrite this handoff snapshot |

## 4. Open decisions

Q-34 (schema/role identifiers), Q-35 (four-connection role cap), and Q-36 (Config Server repository topology) remain open with defaults applied. Q-33 is answered (`pgsty/minio`). None blocks P0-T12.

## 5. Known broken / partial

- Workspace import PR #1 is merged to `main` (`05ab9f8`); P0-T11 is committed and pushed on `feat/p0-platform-services-t11`, awaiting its PR review/merge.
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
| P0-T12 through P0-T17 and all later-phase service modules | Later tasks; do not pre-build them in this session |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Java | Default PATH has Java 11; use JDK 24 at `C:\Program Files\Java\jdk-24` (builds with Java release 21) |
| Maven | `mvnw.cmd`; Maven wrapper distribution cached under `%TEMP%\khmercraft-maven-cache` |
| Git | `main` tracks merged `origin/main`; current branch `feat/p0-platform-services-t11` tracks `origin/feat/p0-platform-services-t11`; commit identity configured |
| Docker | Docker Desktop 29.5.2 / API 1.54 reachable; Testcontainers cleanup completed |
| Compose stack | Running as project `khmercraft`: Postgres :5432, Redis :6379, RabbitMQ :5672/:15672, Mailpit :1025/:8025, MinIO :9000/:9001; healthy, loopback only |
| Compose credentials | Distinct role passwords and infrastructure credentials are in ignored `deploy/compose/.env`; never put values in tracked files or logs |
| Local fixtures | No seed credentials used; follow spec §22.3 for local seed accounts |
