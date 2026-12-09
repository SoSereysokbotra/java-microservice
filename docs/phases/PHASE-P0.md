# Phase P0 — Foundation and Platform

> **Status:** DONE (2026-12-09) · **Milestone:** M0 · **Gate:** G0 · **Depends on:** — · **Effort:** ~12 person-weeks
> **Spec:** §11.1, §11.2, §11.7, §11.8, §13, §14, §21.2, §22.1 (P0), §23.6
> **Services:** `platform-common`, `platform-security`, `platform-messaging`, `platform-observability`, `platform-test`, `discovery-server`, `config-server`, `api-gateway` (skeleton)

---

## 1. Objective

Make it possible to build, deploy, observe and roll back **one** service end to end. Every later phase pays interest on a missing platform — as duplicated configuration, inconsistent security and improvised tests. This phase exists to stop that.

P0 delivers no product feature. It delivers the rails.

---

## 2. Scope

### 2.1 Deliverables

| # | Deliverable | Detail |
|---:|---|---|
| 1 | Maven reactor | Parent POM (Boot 3.5.x, Cloud 2025.0.x, Java 21), dependency management, module list, `mvnw` committed, Enforcer failing below JDK 21 |
| 2 | `platform-common` | `ErrorCode` enum, `ProblemDetail` factory, dual-envelope renderer (ADR-0019), `Money`, `PageResponse`, `IdGenerator` (UUIDv7), audit base entity, `Clock` bean |
| 3 | `platform-security` | Resource-server config, `CurrentUser` resolver, ownership guard helpers, claim names, `@RequireRole` |
| 4 | `platform-messaging` | Outbox entity + relay, event envelope (Appendix A), idempotent-consumer base, DLQ naming, trace propagation |
| 5 | `platform-observability` | JSON logback encoder with redaction, Micrometer common tags, health contributors, client interceptors |
| 6 | `platform-test` | `AbstractIntegrationTest` (Postgres + Rabbit + Redis singleton containers), JWT test factory, fixture builders, ArchUnit base rules |
| 7 | Infrastructure compose | Postgres 17, Redis 7, RabbitMQ 4, MinIO, Mailpit (OpenSearch optional/off by default) |
| 8 | Database bootstrap | One schema + one role per service; **no cross-schema grants**; connection-budget arithmetic documented |
| 9 | `discovery-server`, `config-server` | Eureka; Config Server on a Git backend for non-secret shared config |
| 10 | `api-gateway` skeleton | Routes everything to a `legacy` upstream by default; CORS allowlist; Redis rate limit; correlation id; `/internal/**` rejected; JWT pre-check wired but tolerant while legacy is upstream |
| 11 | CI pipeline | Path-filtered: format, compile, unit/slice, integration, contract, scans, image build |
| 12 | Observability baseline | Prometheus, Grafana, Loki, Tempo; four dashboards scaffolded; three baseline alerts with runbook links |
| 13 | Runbook set | The eight runbooks from [`../ops/RUNBOOK_INDEX.md`](../ops/RUNBOOK_INDEX.md) created with the template (content may be thin, links must work) |
| 14 | Reference service | One trivial service (`ping`-class) proving build → image → deploy → health → trace → rollback |

### 2.2 Explicitly out of scope

No domain tables, no auth, no product endpoints, no seed catalogue beyond what the reference service needs. Do not pre-create another service's schema.

---

## 3. Tasks

| ID | Task | Notes |
|---|---|---|
| [x] P0-T1 | Create repository layout per §11.1; keep legacy folders untouched | Do not restructure `apps/` |
| [x] P0-T2 | Parent POM with dependency management and Enforcer | `<parameters>true</parameters>`; Spring Cloud pinned explicitly; all eight P0 reactor modules have inheriting child POMs |
| [x] P0-T3 | `platform-common` with error model, `Money`, `IdGenerator`, `PageResponse` | Zero Spring Web/JPA compile dependencies; 16 unit tests pass |
| [x] P0-T4 | Dual-envelope error renderer + exhaustive mapping test | ADR-0019; five golden scenarios both modes; exhaustive status mapping; 29 common tests pass |
| [x] P0-T5 | `platform-security` resource-server config | Algorithm pinned RS256; permissive while no auth service exists. Done: RS256-pinned JWKS decoder + claim validator, permissive filter, `@RequireRole`, `CurrentUser`, `OwnershipGuard`, dual-envelope 401/403; 64 security tests pass. Q-27…Q-30, TD-009 |
| [x] P0-T6 | `platform-messaging`: outbox table migration, relay, envelope, consumer base | Relay uses `FOR UPDATE SKIP LOCKED`; publisher confirms. Done: platform `V1` (outbox/idempotency/processed_events), Appendix A envelope, outbox writer, confirmed relay + retention, idempotent consumer base, retry→`dlq.<queue>`, traceparent. 34 unit + 20 Testcontainers ITs (`OutboxRelayIT` green). Q-31, Q-32, TD-010 |
| [x] P0-T7 | `platform-observability`: JSON encoder, redaction rules + unit test | Done (S010): JSON Logback encoder, required fields, sensitive-value redaction, Micrometer common tags and outbox backlog gauge; redaction, tags and gauge unit tests pass |
| [x] P0-T8 | `platform-test`: container base class, JWT factory, fixtures | Done (S012): singleton Postgres/RabbitMQ/Redis containers with a random-port Spring Boot base; RS256 test tokens use the platform decoder and claim checks; UUIDv7 BUYER/SELLER/ADMIN fixture builders; reusable ArchUnit layer checks; Maven Enforcer bans H2 transitively |
| [x] P0-T9 | `deploy/compose/docker-compose.dev.yml` with all infrastructure | Health checks on every container. Done (S009): Postgres 17, Redis 7.4 (auth), RabbitMQ 4.1, Mailpit, MinIO (`pgsty/minio`, digest-pinned, Q-33) all healthy via `up --wait`; OpenSearch behind `--profile search`. Ports on 127.0.0.1; credentials from gitignored `.env` |
| [x] P0-T10 | Postgres init: schemas, roles, grants, extension list | Done (S011): 19 service schemas and login roles with no cross-schema grants, `pg_trgm`, per-role 4-connection limit; `SchemaIsolationIT` green; connection budget documented in `docs/ops/database.md` |
| [x] P0-T11 | `discovery-server` and `config-server` running | Done (S015): standalone Eureka and Git-backed Config Server; graceful shutdown and liveness/readiness probes; registry/config retrieval integration tests pass; config repository layout and secret boundaries documented |
| [x] P0-T12 | Gateway skeleton with `legacy` default route, CORS, rate limit, correlation id | Done (S016): Spring Cloud Gateway catch-all legacy route; configured credentialed CORS; cookie mutation same-origin guard; distributed Redis/Bucket4j 300/15 min plus conservative local Bucket4j fallback; optional tolerant RS256 pre-check and trusted-header replacement; generated/propagated correlation IDs; `/internal/**` rejected. `GatewayRouteIT` (5) and `Bucket4jRateLimiterTest` pass |
| [x] P0-T13 | Reference service end to end | Done (S017): opt-in container health, POST ping, transactional state + outbox publish, propagated trace verified; gateway route and schema isolation proof included |
| [x] P0-T14 | CI pipeline with path filters and all gates | Done (S018-S020): PR #3 merged to `main` (`1b4514e`, 2026-12-09). CI run 48218074125 green. Scoped waiver (ADR-0021) covers only CVE-2026-47884/CVE-2026-47890 until 2027-06-30; gate remains fail-closed otherwise (ISS-012/TD-011). |
| [x] P0-T15 | Dashboards + three alerts + runbooks scaffolded | Done (S021/S024): 4 Grafana dashboards (`deploy/observability/grafana/dashboards/*.json`), 3 Prometheus alerts with `runbook` annotations (`deploy/observability/prometheus/alerts.yml`), 8 runbooks scaffolded in `docs/ops/` and mapped in `RUNBOOK_INDEX.md`. Observability compose profile (`prometheus/grafana/loki/tempo/promtail`). Runtime evidence S024: Prometheus scrapes `reference-service`, `High5xxErrorRate` fired against a deliberate 500 and carried its `docs/ops/deploy-rollback.md` runbook annotation; Grafana/Loki/Tempo healthy. |
| [x] P0-T16 | Seed script skeleton (idempotent, dev-profile gated) | Done (S022): `scripts/seed/dev/{README.md,seed-dev.sql,run-seed-dev.ps1,run-seed-dev.sh}`. Gated by `KC_SEED_PROFILE=dev`; idempotent SQL (fixed UUID + `ON CONFLICT DO NOTHING`, schema/table existence guard). Verified against running local Postgres: applied twice (no duplicate, row present). Domain data remains TODO for owning phases per spec 22.3. |
| [x] P0-T17 | `docs/agent/PROGRESS.md` initialised with all phases | Done (S014/S023 confirm): `docs/agent/PROGRESS.md` lists P0-P13 with gate/verification columns; P0 marked `IN_PROGRESS`. |

---

## 4. Dependencies and prerequisites

- JDK 21 (Temurin) installed or the Docker builder image available; the repo's Java 11 is insufficient (spec §11.8 note).
- Docker with Compose v2.
- No dependency on any other phase.

---

## 5. Testing requirements

| Test | Asserts |
|---|---|
| `IdGeneratorTest` | UUIDv7 monotonic within a millisecond, version/variant bits correct |
| `MoneyTest` | `HALF_UP` at 2 decimals, no float anywhere, equality by value |
| `ErrorEnvelopeTest` | every `ErrorCode` renders the documented status in **both** envelope modes; `details` omitted when empty |
| `RedactionTest` | token/password/account/long-base64 never appear in a rendered log line |
| `OutboxRelayIT` | state change + event row commit atomically; relay publishes exactly once; killing the relay mid-batch loses nothing and duplicates nothing — **green since P0-T6** ("duplicates nothing" = no duplicate *effect*: a crash before commit redelivers the same event ids, which consumer dedupe absorbs) |
| `SchemaIsolationIT` | a service role cannot select from another service's schema |
| `GatewayRouteIT` | legacy default route; `/internal/**` rejected externally; correlation id generated and propagated; CORS allowlist and same-origin cookie mutation guard; Redis rate limit returns 429 with `Retry-After` |
| `Bucket4jRateLimiterTest` | Redis failure falls back to a stricter per-instance Bucket4j limit |
| `ArchUnitBaseTest` | layer rules (§2.2 of `ENGINEERING_STANDARDS.md`) are enforced from the first service onward; exercised against representative API/service/domain/repo packages |
| `AbstractIntegrationTestIT` | the base class starts Postgres, RabbitMQ and password-protected Redis, wires a `RANDOM_PORT` Spring app, and successfully connects to each dependency |
| `ReferenceServiceIT` | readiness health; POST ping persists a row, appends and publishes the synthetic outbox event, and preserves the incoming trace id in outbox headers |

No acceptance-test IDs from §22.2 apply to P0; the gate is infrastructure evidence instead.

---

## 6. Exit gate (G0)

- [x] `docker compose up` brings up every dependency from a clean checkout. (S009/S021/S023: infra + observability+reference profiles healthy on 2026-12-09)
- [x] `./mvnw -q verify` passes on the skeleton modules. (S017/S018/S019/S020: 169 tests, 0 failures/errors/skips; CI green on main)
- [x] The reference service runs through the full path: CI -> image -> deploy -> health check. (S017 local + S018 CI image build/Trivy; S023 running container healthy) <!--was: → image → deploy → health check.
- [x] One request through the gateway produces **one trace** spanning gateway -> service -> database. (S024: `POST /reference/ping` through the running gateway; Tempo `/api/traces/{id}` returned 8 batches for one trace id with `api-gateway` HTTP spans, `reference-service` HTTP span and a `reference.db.insert` span tagged `db.system=postgresql`) <!--was: → service → database.
- [x] A deliberate 500 in the reference service triggers a test alert and the alert links to a runbook. (S024: 500s driven for >10 min via the reference-profile-only `/reference/fail-drill`; Prometheus `/api/v1/alerts` shows `High5xxErrorRate` `firing` with annotation `runbook=docs/ops/deploy-rollback.md`)
- [x] Rollback of the reference service is one command, demonstrated and timed. (S024: `REFERENCE_IMAGE_TAG=previous docker compose ... up -d --no-deps --force-recreate reference-service` restored image `d85d893c83e8` in 18.5 s with readiness 200; roll-forward to `bc3327e5a063` took 1.6 s)
- [x] Redaction test green.
- [x] JSON logs verified in a running service container. (S023: `docker logs khmercraft-reference-service-1` shows structured JSON log lines)
- [x] Schema isolation proven by `SchemaIsolationIT`.
- [x] Rate limiter active at the gateway (429 demonstrated under burst). (S024 live burst against the running gateway: 310 x 302 then 20 x 429 with `Retry-After: 1`)
- [x] `PROGRESS.md` updated; `HANDOFF.md` written; completion report appended below. (S024: P0 closed at 100%, G0 MET, completion report in §9 below and `PROGRESS.md` §5)

P0-T13 evidence (S017): `ReferenceServiceIT` (2 tests) passes, including health, persisted ping, published outbox event, and traceparent. `GatewayRouteIT` exercises the gateway route and W3C trace propagation. The pinned image was built and started with the `reference` Compose profile; readiness and POST ping succeeded, and a live request through the gateway to the container produced one trace ID in the response and published outbox headers. Compose config validation and `SchemaIsolationIT` passed. The full reactor completed with 169 tests, 0 failures/errors/skips across 31 reports on JDK 24. This closes T13 only; CI, collected distributed trace, alerting, rollback timing, and remaining G0 items are still open for T14-T17 / phase exit.

P0-G0 runtime evidence (S024, 2026-12-09):
- Trace: gateway (host `spring-boot:run`, OTLP to Tempo) -> reference container -> PostgreSQL. Tempo query for trace `ab8b980b42b9f53e9c5d2d1383892055` returned one trace with `api-gateway` spans, `reference-service` `http post /reference/ping`, and `reference.db.insert` (`db.system=postgresql`). Two supporting defects were fixed: Tempo's OTLP receiver had no explicit `endpoint` (nothing listened on 4318), and no `micrometer-registry-prometheus` was on the classpath, so `/actuator/prometheus` was 404.
- Alert: `High5xxErrorRate` transitioned pending then `firing` under sustained deliberate 500s (drill endpoint enabled only with the `reference` profile), with `runbook=docs/ops/deploy-rollback.md`. Prometheus scrape target `reference-service` added; its job name deliberately avoids the `khmercraft-*` `ServiceDown` pattern so an absent reference profile does not page.
- Rollback: one command using `REFERENCE_IMAGE_TAG=previous`; measured 18.5 s (forced recreate + start), readiness 200, container image id equals the previous image. Roll-forward measured 1.6 s.
- Rate limit: live burst through the gateway produced 20 x `429` with `Retry-After: 1` after the 300/15 min budget.
- `./mvnw -q verify`: 169 tests, 0 failures, 0 errors, 0 skipped.

P0-T14 evidence (S018): `.github/workflows/ci.yml` runs path-selected Maven verification, contract validation, dependency review, Gitleaks, and a non-root reference image build with Trivy scanning. JaCoCo, Checkstyle, and SpotBugs are bound to Maven `verify`; P0 Pact provider verification remains deferred under Q-01. Local `mvnw.cmd -q verify` and the remote Maven job passed: 169 tests, 0 failures/errors/skips across 31 reports. GitHub PR #3 also passed contracts, secret, path-selection, whitespace, and (after repository dependency graph enablement) dependency review. Its first image scan found 16 high OS-package findings and 11 high + 7 critical Java dependency findings; the critical Spring Framework CVEs have no public fix on the spec-pinned Spring Boot 3.5.x line. User answered Q-37 to retain Boot 3.5 and leave PR #3 blocked. Compatible Jackson, pgJDBC, RabbitMQ client, and Tomcat patches are now selected; the reference image build upgrades Ubuntu packages. `mvnw.cmd -q verify` passes again (169 tests, 0 failures/errors/skips), and the updated reference image builds as non-root. The follow-up Trivy result is pending. T14 remains open under ISS-012 until the scan findings are resolved under the approved baseline and all PR checks pass. T15-T17 and the G0 exit evidence remain open.

---

## 7. Risks and watch items

| Risk | Watch for | Response |
|---|---|---|
| Platform built too thin | Later phases re-implementing config, security, error handling | If any later phase adds a `@RestControllerAdvice` or its own outbox, stop and fix the platform |
| Shared library too fat | `platform-common` accumulating business rules | ArchUnit rule: no domain types in platform modules |
| Compose drift from production | Staging/prod needing different configuration shape | Same structure, different values only |
| Redis as a hard dependency | Gateway failing when Redis is down | Degrade to conservative per-instance limit, never unlimited |
| Schema leakage | Cross-schema query slipping in | Grants + test + review |

---

## 8. Documentation to update

`PROGRESS.md`, `HANDOFF.md`, `SESSION_LOG.md`, `INFRASTRUCTURE_AND_DEPLOYMENT.md` if the topology differs, `OBSERVABILITY_AND_SLO.md` with the concrete dashboard/alert names, `DATA_MODEL.md` with the actual schema/role naming, `AGENTS.md` §12 if the commands change.

---

## 9. Completion report

```text
Phase: P0 — Foundation and Platform
Endpoints: 1 reference endpoint (not a product endpoint) + 1 reference-profile-only failure-drill endpoint
BRs covered: none (platform only)
Tests: 169 added, green (`./mvnw -q verify`)
Test IDs green: n/a — infrastructure evidence listed in §6
Migrations: platform outbox_events, idempotency_keys, processed_events; reference_pings
Events published: platform.reference.pinged.v1 (proves the outbox)
Events consumed: reference consumer (proves the base class)
Deviations: Q-01 Pact provider checks deferred to P6; Q-27…Q-32 security/messaging defaults applied; Q-33 pgsty/minio; Q-34/Q-35 schema/connection defaults; Q-37 + ADR-0021 scoped Trivy waiver
Contract diff: n/a — no product API yet
Docs updated: PHASE-P0.md, PROGRESS.md, HANDOFF.md, SESSION_LOG.md, OBSERVABILITY_AND_SLO.md, INFRASTRUCTURE_AND_DEPLOYMENT.md, deploy-rollback.md, BUGS.md, LESSONS_LEARNED.md, MISTAKES.md
Verification: docker compose up (infra + observability + reference) + ./mvnw -q verify -> all profiles healthy; 169 tests, 0 failures/errors/skips; G0 runtime drills green (trace, alert-fire, rollback 18.5 s, 429 burst)
Handoff written: yes
```

---

*This phase is never skipped. Its gate is the precondition for P1.*
