# Progress Board

> **Status:** LIVE — updated at the end of every session · **Owner:** current agent · **Last updated:** 2026-12-09 — P0 closed, G0 MET; P1-T1…T3 complete (S026)
> **Rule:** this file describes what actually happened. When it disagrees with the roadmap, this file is right and the roadmap gets corrected.

---

## 1. Current state

| Field | Value |
|---|---|
| Project status | `IN PROGRESS` |
| Current phase | `P1` |
| Phase status | `IN_PROGRESS` (P1 claimed 2026-12-09; P0 is DONE with G0 MET) |
| Last completed phase | P0 — Foundation and Platform (G0 MET, 2026-12-09) |
| Current milestone | M1 Identity |
| Next milestone gate | G1 |
| Blocking issues | none (ISS-012 mitigated by ADR-0021/TD-011) |

---

## 2. Phase status

Legend: `NOT STARTED` · `READY` (dependencies met) · `IN_PROGRESS` · `BLOCKED` (dependency red) · `DONE` (gate passed) · `DEFERRED`

| Phase | Name | Status | % | Gate | Verification command | Last verified |
|---|---|---|---:|---|---|---|
| P0 | Foundation and platform | DONE | 100 | G0 | `docker compose up` + `./mvnw -q verify` | 2026-12-09 (S024): 169 tests, 0 failures/errors/skips; G0 runtime drills green — trace gateway->service->DB in Tempo, deliberate 500 fired `High5xxErrorRate` with runbook, one-command rollback 18.5 s, 429 burst with `Retry-After` |
| P1 | Edge and identity (`auth-service`) | IN_PROGRESS | 15 | G1 | `./mvnw -q -pl services/auth-service -am verify` (`test` skips `*IT`; use `verify`) | 2026-12-09 (S026): 16 tests green |
| P2 | Catalog read path | NOT STARTED | 0 | G2 | `./mvnw -q -pl services/catalog-service -am test` | — |
| P3 | Store read path | NOT STARTED | 0 | G2 | `./mvnw -q -pl services/store-service -am test` | — |
| P4 | Cart | NOT STARTED | 0 | G3 | `./mvnw -q -pl services/cart-service -am test` | — |
| P5 | Orders | NOT STARTED | 0 | G3 | `./mvnw -q -pl services/order-service -am test` | — |
| P6 | Payments and subscriptions | NOT STARTED | 0 | G3 | `./mvnw -q -pl services/payment-service -am test` | — |
| P7 | Store writes and media | NOT STARTED | 0 | G2/G4 | `./mvnw -q -pl services/media-service,services/store-service,services/catalog-service -am test` | — |
| P8 | Reviews | NOT STARTED | 0 | G4 | `./mvnw -q -pl services/review-service -am test` | — |
| P9 | Payouts | NOT STARTED | 0 | G4 | `./mvnw -q -pl services/payout-service -am test` | — |
| P10 | Promotions and discounts | NOT STARTED | 0 | G4 | `./mvnw -q -pl services/promotion-service -am test` | — |
| P11 | POS | NOT STARTED | 0 | G4 | `./mvnw -q -pl services/pos-service -am test` | — |
| P12 | Support, notifications, analytics, share, admin | NOT STARTED | 0 | G5 | `./mvnw -q verify` | — |
| P13 | Gateway rewrites and cutover rehearsal | NOT STARTED | 0 | G6 | `./mvnw -q verify` + parity report | — |

---

## 3. Milestone gates

| Gate | Milestone | Status | Evidence location | Signed by / date |
|---|---|---|---|---|
| G0 | M0 Foundation | MET | `PHASE-P0.md` §6 | Buffy, 2026-12-09 (S024) |
| G1 | M1 Identity | NOT MET | `PHASE-P1.md` §6 | — |
| G2 | M2 Read parity | NOT MET | `PHASE-P2.md` / `PHASE-P3.md` | — |
| G3 | M3 Money safe | NOT MET | `PHASE-P5.md` / `PHASE-P6.md` | — |
| G4 | M4 Seller complete | NOT MET | `PHASE-P9.md` §6 | — |
| G5 | M4 Admin complete | NOT MET | `PHASE-P12.md` §6 | — |
| G6 | M5 Decommission-ready | NOT MET | `PHASE-P13.md` §6 | — |

---

## 4. Active tasks

| Phase | Task id | Description | Status |
|---|---|---|---|
| P0 | P0-T1, P0-T2 | Repository layout and parent POM / Java Enforcer / P0 reactor | complete |
| P0 | P0-T1 … P0-T3 | Repository scaffold, Maven reactor, and platform-common primitives | complete |
| P0 | P0-T1 … P0-T4 | Repository scaffold, Maven reactor, platform-common primitives, and dual error rendering | complete |
| P0 | P0-T5 | `platform-security` RS256-pinned resource-server config (permissive) | complete |
| P0 | P0-T6 | `platform-messaging` outbox, relay, envelope, consumer base | complete |
| P0 | P0-T9 | dev compose stack | complete: 5 services healthy (MinIO via `pgsty/minio`, Q-33) |
| P0 | P0-T7 | `platform-observability`: JSON logging, redaction test, Micrometer common tags, outbox backlog gauge | complete (Codex S010; full reactor green) |
| P0 | P0-T10 | PostgreSQL schemas, per-service roles/grants, extensions and isolation test | complete (Codex S011; full reactor green) |
| P0 | P0-T8 | `platform-test`: container base class, JWT factory, fixtures, ArchUnit rules, H2 ban | complete (Codex S012; full reactor green) |
| P0 | P0-T11 | `discovery-server` Eureka, Git-backed `config-server`, and config repository layout | complete (S015; full reactor green) |
| P0 | P0-T12 | Reactive gateway skeleton, CORS, same-origin CSRF guard, Redis/Bucket4j rate limits, correlation id and optional JWT pre-check | complete (S016; 5 integration + 1 unit test green) |
| P0 | P0-T13 | Reference service end-to-end harness | complete (S017; 169 full-reactor tests green) |
| P0 | P0-T14 | CI pipeline with path filters and all gates | complete (S020/S021 verification): PR #3 merged to `main` (`1b4514e`), CI run 48218074125 green; scoped waiver ADR-0021/TD-011 active |
| P0 | P0-T15 | Dashboards + three alerts + runbooks scaffolded | complete (S021): merged to `main` (`cb38a99`), CI 48239920479 green; runtime rules/dashboards verified; alert-fire drill still open under G0 |
| P0 | P0-T16 | Seed script skeleton (idempotent, dev-profile gated) | complete (S022): `scripts/seed/dev/*` added; gated+idempotent; applied twice against local Postgres |
| P0 | P0-T17 | `docs/agent/PROGRESS.md` initialised with all phases | complete (S023): `docs/agent/PROGRESS.md` lists P0-P13 with gate/verification columns; P0 marked `IN_PROGRESS`. |
| P0 | P0-T15 (G0 evidence) | dashboards, alerts, runbooks exercised | complete (S024): alert fired with runbook link; trace and rollback evidence captured |
| P1 | P1-T1 | Flyway migrations for the 7 auth tables + outbox | complete (S025): `V2__auth_schema.sql` applies §6.2 DDL on platform `V1`; `AuthSchemaIT` green |
| P1 | P1-T2 | `User` entity, enums, BCrypt(12) encoder | complete (S025): `UserTest` + `AuthConfigurationTest` green |
| P1 | P1-T3 | Buyer registration: validation, normalisation, `409 EMAIL_IN_USE`, code issue, `user.registered.v1` | complete (S026): `RegistrationIT` 7 tests green; `201 {message,email}`, no session |

---

## 5. Completion reports

Append one block per closed phase, using the `AGENTS.md` §9 format. Newest last.

```text
Phase: P0 — Foundation and Platform
Endpoints: 1 reference endpoint (not a product endpoint) + 1 reference-profile-only failure-drill endpoint
BRs covered: none (platform only)
Tests: 169 added, green (`./mvnw -q verify`)
Test IDs green: n/a — infrastructure evidence listed in PHASE-P0.md §6
Migrations: platform outbox_events, idempotency_keys, processed_events; reference_pings
Events published: platform.reference.pinged.v1 (proves the outbox)
Events consumed: reference consumer (proves the base class)
Deviations: Q-01 Pact provider checks deferred to P6; Q-27…Q-32 defaults applied; Q-33 pgsty/minio; Q-37 + ADR-0021 scoped Trivy waiver
Contract diff: n/a — no product API yet
Docs updated: PHASE-P0.md, PROGRESS.md, HANDOFF.md, SESSION_LOG.md, OBSERVABILITY_AND_SLO.md, INFRASTRUCTURE_AND_DEPLOYMENT.md, deploy-rollback.md, BUGS.md, LESSONS_LEARNED.md, MISTAKES.md
Verification: docker compose up (infra + observability + reference) + ./mvnw -q verify -> all profiles healthy; 169 tests, 0 failures/errors/skips; G0 drills green
Handoff written: yes
```

---

## 6. Blockers and risks snapshot

| Type | Item | Impact | Reference |
|---|---|---|---|
| Environment | Java 11 is the default; JDK 24 is available and platform-common sources/tests compile with release 21 | use JDK 21 in CI; JDK 24 is the verified local fallback | ISS-001 |
| Dependency | Docker engine reachable; compose stack runs (Postgres, Redis, RabbitMQ, Mailpit, MinIO healthy) | MinIO is a third-party rebuild (digest-pinned) | ISS-002, ISS-010 (mitigated) |
| Decision | Q-01 contract tool, Q-02 frontend scope; Q-27…Q-32 security/messaging interpretations (defaults applied) | not blocking P0 | [`../decisions/open-questions.md`](../decisions/open-questions.md) |
| Documented | Spec self-inconsistencies reconciled (ADMIN-8, PROMO-8, SEC-2 vs §8.6) | none — defaults applied | Q-23, Q-24, Q-25 |

Full register: [`ISSUES.md`](ISSUES.md).

---

## 7. Metrics (updated at each phase close)

| Metric | Value |
|---|---:|
| Phases closed | 1 / 14 |
| Milestone gates met | 1 / 7 |
| Acceptance ids green | 0 / ~130 |
| Services implemented | 0 / 19 |
| Migrations applied | 2 (platform `V1` + auth `V2`; S025) |
| Events wired | 0 / ~40 |
| Open Q-entries | 30 open (Q-01…Q-18, Q-23…Q-32, Q-34…Q-36); Q-33 and Q-37 answered |
| Open bugs | 0 |
| Technical debt items | 10 (TD-001…TD-010) |

---

## 8. How to update this file

1. Set the phase `IN_PROGRESS` when you claim it (agent id, date, scope) — in §2 and §4.
2. Tick tasks in the phase file, not here; this file carries the phase-level percentage.
3. On completion: status `DONE`, % = 100, gate row updated, completion report appended in §5, metrics in §7 updated.
4. On blocking: status `BLOCKED` + an `ISSUES.md` entry + the blocking id here.
5. Never mark `DONE` without the gate evidence in the phase file.

---

*This board is the project's pulse. A stale board is worse than no board: it causes the next agent to redo work or skip a gate.*
