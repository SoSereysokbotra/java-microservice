# Handoff

> **Status:** LIVE — rewritten at the end of every session. Snapshot after P0-T14 local verification.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS`; T14 implementation complete on `feat/p0-ci-t14`; G0 is not met |
| Last completed task | P0-T14: path-filtered GitHub Actions workflow and Maven quality gates |
| Next exact action | Commit and push the T14 branch, create its PR, inspect and resolve required checks, then squash-merge; after merge create `feat/p0-observability-t15` from latest `main` and start P0-T15 by reading §3 of `docs/phases/PHASE-P0.md` and its observability/runbook references |

## 2. Verification status

| Command | Actual result |
|---|---|
| `mvnw.cmd -q verify` on JDK 24 | Exit 0; 169 tests, 0 failures/errors/skips across 31 reports; JaCoCo, Checkstyle, SpotBugs passed |
| `bash -n scripts/ci/select-maven-projects.sh scripts/ci/verify-contracts.sh` | Passed |
| `scripts/ci/verify-contracts.sh` | Passed; no OpenAPI or AsyncAPI contracts are defined in P0 |
| CI YAML parse with PyYAML 6.0.3 | Passed |
| `git diff --check` | Passed before final documentation edits; rerun after staging |
| GitHub PR checks | Not run yet; branch must be pushed and PR opened |

## 3. Files touched

| Path | Purpose |
|---|---|
| `.github/workflows/ci.yml`, `scripts/ci/*`, `config/checkstyle/checkstyle.xml` | Path-filtered Maven, contract, dependency, secret, image, and style CI checks |
| `pom.xml`, `mvnw` | Enforce coverage, Checkstyle, SpotBugs in `verify`; make wrapper executable on Linux |
| `platform/platform-common/src/test/.../ErrorEnvelopeTest.java`, `platform/platform-messaging/src/test/.../EventEnvelopeTest.java`, `platform-services/gateway/src/main/.../CorrelationIdFilter.java`, `platform-services/gateway/src/test/.../Bucket4jRateLimiterTest.java` | Resolve Checkstyle findings discovered by the new gate |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md`, `docs/quality/QUALITY_GATES.md`, `docs/phases/PHASE-P0.md` | Document workflow, gates, and T14 evidence |
| `docs/agent/BUGS.md`, `docs/agent/PROGRESS.md`, `docs/agent/SESSION_LOG.md`, `docs/agent/HANDOFF.md` | Record static-analysis fixes, progress, session evidence, and resumable state |

## 4. Open decisions

- No new decision is needed for T14. Pact provider verification remains deferred per Q-01.
- GitHub PR action results are pending. The workflow includes Gitleaks, dependency review, and Trivy; merge only after required checks pass.

## 5. Known broken / partial

- Nothing is broken in local verification. GitHub CI has not run because the T14 branch is not yet pushed and opened as a PR.
- P0 G0 remains open: alert demonstration, timed rollback, and remaining foundation evidence are outstanding. P0-T15 through P0-T17 remain.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md` | Normative specification; use the documented decision process for any change |
| `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative engineering instructions |
| P0-T15 through P0-T17 until the T14 branch is merged | One phase task/branch at a time; begin the next task from latest `main` |
| Later-phase services and completed platform modules | No cross-phase refactoring |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-ci-t14`, based on merged T13 commit `dbcf7b5` |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24`; project compiles with release 21. Default PATH Java 11 is too old |
| Maven | Use `mvnw.cmd` on Windows; Linux CI invokes executable `./mvnw` |
| Docker | Dev stack was running at T14 start: project `khmercraft`, loopback-only ports; T14 did not change its runtime state |
| Local credentials | `deploy/compose/.env` is gitignored; never print or commit its contents |
