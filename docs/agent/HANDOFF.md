# Handoff

> **Status:** LIVE — rewritten at the end of every session. Current snapshot after P0-T13 verification.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS` — P0-T13 complete on `feat/p0-reference-service-t13`; G0 is not met |
| Last completed task | P0-T13: opt-in reference service proves image build, health, gateway trace propagation, database write, and published outbox event |
| Next exact action | Create and merge the T13 PR (`https://github.com/SoSereysokbotra/java-microservice/pull/new/feat/p0-reference-service-t13`) after GitHub CLI authentication; then create `feat/p0-ci-t14` from latest `main`, read P0-T14 details, claim T14, and run the baseline before edits |

## 2. Verification status

| Command | Actual result |
|---|---|
| `mvnw.cmd -q verify` baseline on JDK 24 | Exit 0; 166 tests, 0 failures/errors/skips |
| `mvnw.cmd -q -pl platform-services/reference-service -am '-Dit.test=ReferenceServiceIT' '-Dfailsafe.failIfNoSpecifiedTests=false' integration-test` | Exit 0; 2 `ReferenceServiceIT` tests pass |
| `mvnw.cmd -q verify` with default test forks on JDK 24 | Exit 0; 169 tests, 0 failures/errors/skips across 31 reports |
| `docker compose -f deploy/compose/docker-compose.dev.yml --profile reference config --quiet` | Exit 0 |
| Live Compose health | Postgres, Redis, RabbitMQ, Mailpit, MinIO, and `reference-service` healthy |
| Live gateway → reference → database trace/outbox check | Passed; incoming W3C trace ID appears in response and published outbox headers |
| `git diff --check` | Exit 0 |
| Earlier retry `mvnw.cmd -q -DforkCount=0 verify` | Exit 1; shared Tomcat URL-handler registration prevented later service context startup. Default forked full verify passes; do not use `forkCount=0` for the reactor. |

## 3. Files touched

| Path | Purpose |
|---|---|
| `pom.xml`, `platform-services/reference-service/**` | Add the verification-only ping service, transactional outbox proof, JSON logging, integration tests and Docker image |
| `platform-services/gateway/**` | Route `/reference/**`, enable W3C trace propagation, and verify gateway trace context |
| `deploy/compose/.env.example`, `deploy/compose/docker-compose.dev.yml`, `deploy/compose/postgres/10-service-schemas.sql` | Configure isolated reference credentials, profile, health check and role/schema |
| `platform/platform-test/src/test/java/dev/khmercraft/test/schema/SchemaIsolationIT.java` | Cover reference role/schema isolation |
| `docs/phases/PHASE-P0.md`, `docs/agent/PROGRESS.md`, `docs/agent/ISSUES.md`, `docs/agent/SESSION_LOG.md`, `docs/agent/HANDOFF.md` | Record T13 completion evidence and resumable state |
| `docs/architecture/DATA_MODEL.md`, `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md`, `docs/ops/database.md` | Document harness schema, Compose use and connection budget |

## 4. Open decisions

- No new decision needed for T13. Q-33 is answered: local MinIO uses the digest-pinned `pgsty/minio` image; the third-party builder risk remains documented.

## 5. Known broken / partial

- Nothing is broken in the passing full reactor. P0 G0 remains open: CI, alert demonstration, rollback timing, collected trace evidence, and remaining gate items are incomplete.
- T13 changes have not yet been committed, pushed, or merged. Keep the dev Compose stack and reference service running for the user.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md` | Normative specification; change only through the documented decision process |
| `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative engineering instructions |
| P0-T14 through P0-T17 | Later in-flight tasks; do not pre-build on the T13 branch |
| Later-phase service modules and completed platform modules | No cross-phase refactoring; record follow-up debt instead |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Java | Default PATH has Java 11; use JDK 24 at `C:\Program Files\Java\jdk-24` (project release is 21) |
| Maven | `mvnw.cmd`; wrapper distribution cached under `%TEMP%\khmercraft-maven-cache` |
| Git | Current branch `feat/p0-reference-service-t13` at `87e2952`, pushed to `origin`; no PR has been created. GH CLI is not authenticated (`gh auth status`); branch push succeeded. Never force-push or push directly to `main`. |
| Docker | Docker Desktop reachable; project `khmercraft` infra and reference profile running |
| Ports | Postgres 5432, Redis 6379, RabbitMQ 5672/15672, Mailpit 1025/8025, MinIO 9000/9001, reference service 8081; all host ports bound to `127.0.0.1` |
| Local credentials | Only in ignored `deploy/compose/.env`; do not print or commit |
