# Progress Board

> **Status:** LIVE — updated at the end of every session · **Owner:** current agent · **Last updated:** 2026-12-09 — P0-T14 compatible dependency patches, Netty override verified (S019)
> **Rule:** this file describes what actually happened. When it disagrees with the roadmap, this file is right and the roadmap gets corrected.

---

## 1. Current state

| Field | Value |
|---|---|
| Project status | `IN PROGRESS` |
| Current phase | `P0` |
| Phase status | `IN_PROGRESS` (P0-T14 blocked on ISS-012; P0-T15 not started; G0 remains open) |
| Last completed phase | none |
| Current milestone | M0 Foundation |
| Next milestone gate | G0 Platform ready |
| Blocking issues | ISS-012 / Q-37: T14 PR image scan has unresolved high/critical findings under the mandated Spring Boot 3.5.x baseline. Netty is patched and pushed (`f1fccdd`); the remaining findings are expected to be the two Spring Framework advisories that need Boot 4, still unresolved per Q-37. Keep the PR unmerged |

---

## 2. Phase status

Legend: `NOT STARTED` · `READY` (dependencies met) · `IN_PROGRESS` · `BLOCKED` (dependency red) · `DONE` (gate passed) · `DEFERRED`

| Phase | Name | Status | % | Gate | Verification command | Last verified |
|---|---|---|---:|---|---|---|
| P0 | Foundation and platform | IN_PROGRESS | 76 | G0 | `docker compose up` + `./mvnw -q verify` | 2026-12-09: T14 local Maven gates passed with the Netty override (169 tests, 0 failures/errors/skips); PR #3 run 48117207693 at `f1fccdd` passed all checks except the fail-closed image scan (ISS-012 / Q-37) |
| P1 | Edge and identity (`auth-service`) | NOT STARTED | 0 | G1 | `./mvnw -q -pl services/auth-service -am test` | — |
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
| G0 | M0 Foundation | NOT MET | `PHASE-P0.md` §6 | — |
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
| P0 | P0-T14 | CI pipeline with path filters and all gates | blocked (S019; local and remote Maven gates green; compatible patches for Jackson, pgJDBC, RabbitMQ client, Tomcat, and Netty 4.1.139.Final verified locally in `4f88301`; PR #3 image scan red on the two Spring Framework advisories, ISS-012; user chose to retain Boot 3.5 per Q-37) |
| P0 | P0-T15 … P0-T17 | See [`../phases/PHASE-P0.md`](../phases/PHASE-P0.md) §3 | remaining |

---

## 5. Completion reports

Append one block per closed phase, using the `AGENTS.md` §9 format. Newest last.

```text
(no phases completed yet)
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
| Phases closed | 0 / 14 |
| Milestone gates met | 0 / 7 |
| Acceptance ids green | 0 / ~130 |
| Services implemented | 0 / 19 |
| Migrations applied | 0 |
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
