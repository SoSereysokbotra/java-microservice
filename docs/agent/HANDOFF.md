# Handoff

> **Status:** LIVE — rewritten at the end of every session. Snapshot after compatible dependency patch updates.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS`; P0-T14 is blocked by ISS-012 on `feat/p0-ci-t14`; G0 is not met |
| Last completed task | P0-T13: reference service end-to-end harness, merged to `main` |
| Next exact action | Commit and push the compatible dependency and OS package updates already verified locally; wait for PR #3's Maven and Trivy jobs. Keep PR #3 open and unmerged if the scan remains red. The user chose to retain Boot 3.5 (Q-37). Start P0-T15 from latest `main` only after T14 passes and merges. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| `mvnw.cmd -q verify` on JDK 24 | Exit 0; 169 tests, 0 failures/errors/skips across 31 reports; JaCoCo, Checkstyle, SpotBugs passed |
| `docker build --pull --file platform-services/reference-service/Dockerfile --tag khmercraft/reference-service:t14-patched .` | Exit 0; image built successfully |
| `docker image inspect --format '{{.Config.User}}' khmercraft/reference-service:t14-patched` | `spring:spring` |
| `bash -n scripts/ci/select-maven-projects.sh scripts/ci/verify-contracts.sh` | Passed |
| `scripts/ci/verify-contracts.sh HEAD HEAD` | Passed; no OpenAPI or AsyncAPI contracts are defined in P0 |
| CI YAML parse with PyYAML 6.0.3 | Passed |
| `git diff --check` on changed tracked files | Passed before this handoff update |
| GitHub PR #3, Maven job | Passed; full reactor, coverage, Checkstyle, SpotBugs |
| GitHub PR #3, contracts, secret scan, path selection, whitespace | Passed |
| GitHub PR #3, first Trivy scan | Failed as designed: 16 high OS findings and 11 high + 7 critical Java findings |
| GitHub PR #3, dependency review | First attempt failed because dependency graph was disabled. Repository dependency graph and vulnerability alerts were enabled; rerun passed. |
| GitHub PR #3 at commit `7a31fcf` | Maven and all other checks passed; Trivy image scan failed on high/critical findings. The compatible dependency and OS-package updates are not pushed yet. |

## 3. Files touched

| Path | Purpose |
|---|---|
| `.github/workflows/ci.yml`, `scripts/ci/*`, `config/checkstyle/checkstyle.xml` | Path-filtered Maven, contract, dependency, secret, image, and style CI checks |
| `pom.xml`, `mvnw` | Enforce coverage, Checkstyle, SpotBugs in `verify`; make wrapper executable on Linux |
| `platform/platform-common/src/test/.../ErrorEnvelopeTest.java`, `platform/platform-messaging/src/test/.../EventEnvelopeTest.java`, `platform-services/gateway/src/main/.../CorrelationIdFilter.java`, `platform-services/gateway/src/test/.../Bucket4jRateLimiterTest.java` | Resolve Checkstyle findings discovered by the new gate |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md`, `docs/quality/QUALITY_GATES.md`, `docs/phases/PHASE-P0.md` | Document CI, gate prerequisites, findings, and T14 state |
| `docs/agent/BUGS.md`, `docs/agent/ISSUES.md`, `docs/agent/PROGRESS.md`, `docs/agent/SESSION_LOG.md`, `docs/agent/HANDOFF.md`, `docs/decisions/open-questions.md` | Record style fixes, security blocker, open decision, progress, and resumable state |

## 4. Open decisions

- Q-37 is answered: retain the normative Spring Boot 3.5.x baseline and leave PR #3 blocked. Do not suppress scan findings or make a major-version change.
- Q-01 remains open; Pact provider checks are deferred to P6.
- PR #3 is https://github.com/SoSereysokbotra/java-microservice/pull/3. Do not merge until the vulnerability policy is resolved and every check passes.

## 5. Known broken / partial

- Local and remote Maven verification passes. The remote image scan fails on high/critical OS and Java dependencies; this blocks PR merge. See ISS-012. The user chose to retain the Boot 3.5 baseline in Q-37.
- The initial Dependency Review attempt failed while the repository dependency graph was disabled. Dependency graph and vulnerability alerts are enabled now; its rerun passed.
- P0 G0 remains open: alert demonstration, timed rollback, and other foundation evidence are still outstanding. P0-T14 is not complete; T15-T17 remain.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative source; any baseline change needs the documented decision process |
| P0-T15 through P0-T17 until the T14 PR is resolved and merged | Follow the user's branch sequence and phase ownership rules |
| Later-phase services and completed platform modules | No cross-phase refactoring |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-ci-t14`, PR #3, based on merged T13 commit `dbcf7b5` |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24`; project compiles with release 21. Default PATH Java 11 is too old |
| Maven | Use `mvnw.cmd` on Windows; Linux CI invokes executable `./mvnw` |
| Docker | Dev stack was running at T14 start: project `khmercraft`, loopback-only ports; T14 did not change its runtime state |
| GitHub repo security | Dependency graph and vulnerability alerts enabled so Dependency Review can run |
| Local credentials | `deploy/compose/.env` is gitignored; never print or commit its contents |
