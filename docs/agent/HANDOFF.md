# Handoff

> **Status:** LIVE — rewritten at the end of every session. This is the current resumable snapshot.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P0 — Foundation and Platform` |
| Phase status | `IN_PROGRESS` — P0-T12 complete (S016, 2026-12-08); current branch `feat/p0-gateway-t12`; commit/push/merge follow-up is the next exact action |
| Last completed task | P0-T12: reactive gateway skeleton, Redis rate limit, CORS/same-origin guard, correlation id, optional JWT pre-check |
| Next exact action | Commit the verified T12 outcome on `feat/p0-gateway-t12`, push the branch, then fast-forward merge it to `main` per the user's standing instruction. P0-T13 follows from the merged main. |

## 2. Verification status

| Command | Actual result |
|---|---|
| `mvnw.cmd -q verify` baseline on JDK 24 | Exit 0; 160 tests, 0 failures/errors/skips across 28 reports |
| `mvnw.cmd -q -pl platform-services/gateway -am clean verify` on JDK 24 | Exit 0; gateway tests green (5 `GatewayRouteIT`, 1 `Bucket4jRateLimiterTest`) |
| `mvnw.cmd -q -pl platform/platform-messaging -am verify` on JDK 24 | Exit 0; messaging Testcontainers suite green after an earlier transient RabbitMQ startup timeout |
| `mvnw.cmd -q verify` final on JDK 24 | Exit 0; 166 tests, 0 failures/errors/skips across 30 reports |
| `git diff --check` | Exit 0 |

## 3. Files touched

| Path | Purpose |
|---|---|
| `platform-services/gateway/pom.xml` | Add Spring Cloud Gateway, actuator, Redis, RS256 decoder and Bucket4j dependencies |
| `platform-services/gateway/src/main/` | Implement default legacy route, CORS, correlation ID, `/internal` block, client identity-header stripping, same-origin cookie mutation check, tolerant optional JWT validation, and distributed/fallback rate limiting |
| `platform-services/gateway/src/test/` | Add gateway routing/security/rate-limit integration checks and Redis-outage fallback unit test |
| `docs/phases/PHASE-P0.md` | Record T12 completion and test scope |
| `docs/architecture/INFRASTRUCTURE_AND_DEPLOYMENT.md` | Document gateway settings and fallback behavior |
| `docs/architecture/SECURITY_ARCHITECTURE.md` | Record implemented CSRF guard and optional P0 JWT pre-check |
| `docs/agent/TECH_DEBT.md` | Mark TD-009 same-origin guard as implemented; revalidate when P1 cookie mutations ship |
| `docs/agent/PROGRESS.md` | Record T12 complete, P0 at 71%, and actual full verification result |
| `docs/agent/SESSION_LOG.md` | Append S016 history and commands |
| `docs/agent/HANDOFF.md` | Rewrite this current snapshot |

## 4. Open decisions

No new decisions were required for T12. Existing Q-34, Q-35 and Q-36 remain open with defaults applied; none blocks P0-T13.

## 5. Known broken / partial

- No known build or test failure. An earlier full run hit a Testcontainers RabbitMQ startup timeout; the isolated messaging run and subsequent full reactor passed.
- P0-T12 is complete locally but is not yet committed, pushed or merged.
- P0 G0 remains open for remaining phase tasks and exit-gate evidence (reference service, CI/image path, end-to-end trace, alerts, rollback, etc.).
- TD-009 implementation is in place; P1 must revalidate the guard against real cookie-authenticated mutations.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md` | Normative specification; change only through the documented decision process |
| `AGENTS.md`, `ENGINEERING_STANDARDS.md` | Normative engineering instructions |
| `docs/architecture/*`, `docs/decisions/ADR-*` | Accepted architecture; use the decision process for additional changes |
| `docs/quality/*` | Quality gate ownership; no change in this task |
| P0-T13 through P0-T17 and all later-phase service modules | Later tasks; do not pre-build |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Java | Default PATH has Java 11; use JDK 24 at `C:\Program Files\Java\jdk-24` (builds with Java release 21) |
| Maven | `mvnw.cmd`; wrapper distribution cached under `%TEMP%\khmercraft-maven-cache` |
| Git | Current branch `feat/p0-gateway-t12` from `main` at `2c28611`; commit identity configured; confirm remote auth before pushing |
| Docker | Docker Desktop 29.5.2 / API 1.54 reachable |
| Compose stack | Project `khmercraft`: Postgres :5432, Redis :6379, RabbitMQ :5672/:15672, Mailpit :1025/:8025, MinIO :9000/:9001 |
| Local credentials | Infrastructure values stay only in ignored `deploy/compose/.env`; no seed credentials used |
