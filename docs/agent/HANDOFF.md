# Handoff

> **Status:** LIVE — rewritten at the end of every session. Snapshot after the Netty patch for the T14 image scan.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS`; P0-T14 is blocked by ISS-012 on `feat/p0-ci-t14`; G0 is not met |
| Last completed task | P0-T13: reference service end-to-end harness, merged to `main` |
| Next exact action | Read the Trivy table on run 48117207693 (needs repository admin: `gh auth login` then `gh run view 48117207693 --log`, or open the job page in a browser) to confirm that only `CVE-2026-47884` and `CVE-2026-47890` on `spring-webmvc` remain — the Netty pair is cleared by version arithmetic but was not observed. Then answer the merge policy under Q-37; the scan stays fail-closed either way. Start P0-T15 only after T14 is resolved and merged. |

## 2. Verification status

| Command / check | Actual result |
|---|---|
| `mvnw.cmd -q verify` on JDK 24 (this session, with `netty.version=4.1.139.Final`) | Exit 0; 31 surefire reports, 169 tests, 0 failures, 0 errors, 0 skipped; JaCoCo, Checkstyle, SpotBugs passed |
| Packaged jar inspection of `platform-services/reference-service/target/reference-service-1.0.0-SNAPSHOT.jar` | Ships `netty-codec`, `netty-handler`, `netty-transport`, `netty-buffer`, `netty-common`, `netty-resolver`, `netty-transport-native-unix-common` at `4.1.139.Final`; Boot 3.5.16 BOM manages `4.1.135.Final` |
| Boot BOM check (`spring-boot-dependencies-3.5.16.pom`) | `netty.version=4.1.135.Final`, `spring-framework.version=6.2.19`, `jackson-bom.version=2.21.4` |
| Maven Central `netty-bom` metadata | `4.1.139.Final` exists; the newest 4.1 patch is `4.1.142.Final` (published the same day) |
| `git diff --check` | Clean |
| `git push origin feat/p0-ci-t14` | Pushed `de53f73..f1fccdd` once the request named the branch; two earlier attempts were refused by the session permission policy |
| GitHub PR #3 at `f1fccdd` (run 48117207693) | Dependency review, OpenAPI/AsyncAPI validation, build+tests+coverage+static analysis, path selection, Gitleaks, and changed-file whitespace: all `success`. Reference image built and the non-root assertion passed; the "Fail on high or critical image vulnerabilities" step failed as designed (37 s), so the scan is still red |
| GitHub PR #3 at `1a4083a` (run 48118566840, docs-only) | Same picture: run conclusion `failure`, everything green except the image scan. Confirms the docs-only path does not skip the image gate |
| Trivy finding table at `f1fccdd` | **Not observable from here.** The scan writes a stdout table, job logs need repository admin rights (`/actions/jobs/{id}/logs` → 403), and no SARIF artifact is uploaded. A local reproduction was blocked because it needs the third-party `aquasec/trivy` image |

## 3. Files touched

| Path | Purpose |
|---|---|
| `pom.xml` | Added `netty.version=4.1.139.Final` so the packaged jar carries the patches for both Netty advisories |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md` | Lists the Jackson/pgJDBC/RabbitMQ/Tomcat/Netty overrides and the findings that remain under Q-37 |
| `docs/agent/ISSUES.md` | ISS-012 remediation detail: 34 → 4 findings, Netty now patched, rescan pending |
| `docs/agent/PROGRESS.md`, `docs/phases/PHASE-P0.md`, `docs/agent/SESSION_LOG.md`, `docs/agent/HANDOFF.md` | T14 status, S019 entry, resumable state |

## 4. Open decisions

- Q-37 is answered: retain the normative Spring Boot 3.5.x baseline. The two remaining `spring-webmvc` findings have no fix on that line, so the T14 image gate cannot go green without either a Boot 4 decision or an approved exception to the fail-closed scan policy. Neither is authorized; a human must decide.
- Q-01 remains open; Pact provider checks are deferred to P6.
- PR #3 is https://github.com/SoSereysokbotra/java-microservice/pull/3. Do not merge until the vulnerability policy is resolved and every check passes.

## 5. Known broken / partial

- Local Maven verification is green and the branch is pushed. The remote image scan still fails and blocks PR #3 (ISS-012). The Netty pair is fixed in the packaged jar by version, but the post-patch finding table has not been read: job logs need repository admin rights and no local scanner is available.
- P0 G0 remains open: alert demonstration, timed rollback, and other foundation evidence are still outstanding. P0-T14 is not complete; T15–T17 remain.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative source; any baseline change needs the documented decision process |
| The Trivy severity/ignore configuration in `.github/workflows/ci.yml` | The scan is deliberately fail-closed; suppressing findings is forbidden by Q-37 |
| P0-T15 through P0-T17 until the T14 PR is resolved and merged | Follow the user's branch sequence and phase ownership rules |
| Later-phase services and completed platform modules | No cross-phase refactoring |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-ci-t14`, PR #3, based on merged T13 commit `dbcf7b5`; local head `4f88301`, not pushed |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME` set, `java 24.0.2`); project compiles with release 21. Default PATH Java 11 is too old |
| Maven | Use `mvnw.cmd` on Windows; Linux CI invokes executable `./mvnw`. `-q` hides the surefire summary, so read `target/surefire-reports/TEST-*.xml` for counts |
| Docker | Dev stack running: `khmercraft-{reference-service,postgres,minio,rabbitmq,redis,mailpit}-1`, all healthy |
| Trivy | Not installed locally; the only scan path is the PR #3 job |
| Local images | `khmercraft/reference-service:t14-patched` (from S018), `:local` |
| Local credentials | `deploy/compose/.env` is gitignored; never print or commit its contents |
