# Defect Register

> **Status:** LIVE · **Owner:** current agent · **Rule:** a defect you find but do not fix today is written here today. A defect closed without a root cause and a regression test id is not closed.

---

## 1. Entry format

| Field | Meaning |
|---|---|
| **ID** | `BUG-nnn` (code), `DOC-nnn` (documentation/spec defect) |
| **Severity** | `S1` money/data loss or security, `S2` broken feature, `S3` incorrect behaviour with a workaround, `S4` cosmetic |
| **State** | `OPEN`, `FIXED` (with commit + test), `WONTFIX` (with reason) |

Every `S1`/`S2` entry names the **root cause**, not the symptom, and the **regression test id** that would catch it again. A flaky test quarantined under `EXECUTION_RULES.md` §4 gets an expiry date here.

---

## 2. Open defects

| ID | Sev | Area | Symptom | Root cause | Regression test | State |
|---|---|---|---|---|---|---|
| — | — | — | none recorded yet — no application code exists | — | — | — |

---

## 3. Fixed defects

| ID | Sev | Area | Symptom | Root cause | Fix | Regression guard |
|---|---|---|---|---|---|---|
| DOC-001 | S3 | Documentation | `ISSUES.md`, `BUGS.md`, `MISTAKES.md`, `TECH_DEBT.md`, `LESSONS_LEARNED.md`, `TRACEABILITY.md`, `ops/RUNBOOK_INDEX.md`, `ops/RUNBOOK_TEMPLATE.md` were referenced by `AGENTS.md` §1/§8, `EXECUTION_RULES.md` §6, `QUALITY_GATES.md` §3/§4 and `DEFINITION_OF_DONE.md` L5 — but did not exist, and `SESSION_LOG` S000 stated they had been seeded. | The documents were described in the plan but never written; the session log recorded the intent as if it were the outcome. | All eight created with real content and honest status. | Audit check: every `` `docs/**.md` `` link in the set resolves — see `SESSION_LOG.md` S001 verification. |
| DOC-002 | S3 | Documentation / catalog | `SERVICE_CATALOG.md` listed `review_replies`, `review_flags` and `store_followers` as owned tables although Q-06 and Q-07 default to **not** creating them. | The catalog was written before the conditional decisions were applied and never reconciled. | Marked conditional in the table and in each service section. | Audit cross-check: every catalogued table matches a `DATA_MODEL.md` entry or a Q-default. |
| DOC-003 | S4 | Documentation / model | `DATA_MODEL.md` said "Two spec entries are explicitly invalid" and then listed three. | A count written by hand beside an enumerable list. | Corrected to three. | Audit cross-check: a count word beside a list is recounted against that list. |
| DOC-004 | S2 | Documentation / events | `DATA_MODEL.md` gave `processed_events` the primary key `event_id`, while §21.2 and `ENGINEERING_STANDARDS.md` §7 require `(consumer_group, event_id)`. | Key written from memory instead of copied from the normative table. | Composite key adopted. | The idempotency test that consumes one event in two consumer groups. |
| DOC-005 | S3 | Documentation | `docs/README.md` claimed seventeen standalone ADR files; only `ADR-0017…0019` exist, with `ADR-0001…0016` recorded inline in the index. | The map described the intended layout, not the delivered one. | Corrected, and the rationale for inline recording made visible. | Audit check: every path the docs map claims exists (`ISS-009`). |
| DOC-006 | S3 | Documentation / architecture | `SYSTEM_ARCHITECTURE.md` said "3 platform services plus 16 domain services", which reads as 20 deployables; the catalog defines 19. | Arithmetic in prose, not derived from the catalog. | Corrected to the authoritative count. | Audit check: the deployable count in any document equals the catalog's. |
| DOC-007 | S2 | Spec conformance | The checkout-saga compensation matrix said a paid-then-cancelled order "becomes `REFUNDED`"; §19.2 defines no such `OrderStatus`. | Enum members written from intuition instead of from §19.2. | `orderStatus = CANCELLED`, `refundStatus = PARTIAL/FULL`. | Enum ↔ spec conformance test (`ENGINEERING_STANDARDS.md` §2). |
| DOC-008 | S2 | Spec conformance | The same matrix gave `PAY-9` to the webhook-timeout assertion and `PAY-8` to refunds; both ids mean something else in §22.2. | Acceptance ids quoted from memory. | Corrected against §22.2. | Audit check: every acceptance id cited in a phase or design document exists in §22.2. |
| DOC-009 | S2 | Phase plan / boundary | `AUTH-12` — a P1 gate item — asserted a store row that P1 cannot create, because `store-service` does not exist before P3. | A cross-context operation was planned as a single-service endpoint. | Auth creates the user and emits `user.registered.v1`; store consumes it from P3; each half is asserted in its own phase (Q-26, `ISS-004`). | `AUTH-12` re-run in P3, and the split stated in the completion report. |
| DOC-010 | S3 | Documentation / process | `QUALITY_GATES.md` numbered its internal ladder `G1…G5` while the roadmap's milestone gates are `G0…G6`. | Gate naming chosen locally without checking the roadmap. | Renamed `QG-1…QG-5` with a mapping table. | Audit check: no gate label carries two meanings across the set. |
| DOC-011 | S3 | Documentation / rules | `A-19` demanded a cross-tenant `404` test for *every* endpoint, including public catalog and callbacks where it is meaningless. | A tenant-isolation rule stated without its scope. | Scoped to tenant-scoped resources, with a stated substitute for public endpoints. | Review checklist item: a rule that does not name its scope is not enforceable. |
| DOC-012 | S3 | Documentation / gateway | The rewrite table omitted `/api/seller/**` and `/api/products/{id}/reviews`, both present in the legacy API. | Table built from a partial reading of the legacy routes. | Both added with their owning services. | Route contract test per rewrite rule (`API_CONTRACT_STRATEGY.md` §4). |
| DOC-013 | S3 | Documentation / rules | `ENGINEERING_STANDARDS.md` §5.5 called `Idempotency-Key` both "required" and "optional during migration". | Two eras of the rule left in one sentence. | Honoured everywhere, required on `/api/v1`, optional on legacy paths. | Contract test asserting the header requirement per path family. |
| BUG-001 | S3 | Windows build wrapper | `mvnw.cmd` failed before launching Maven with `Cannot index into a null array` when the Maven cache was a normal directory. | The wrapper indexed `(Get-Item $MAVEN_M2_PATH).Target[0]` even when `Target` was null. | Guarded the target value before using it; normal directories now use the direct cache path. | P0-T2 wrapper smoke: `mvnw.cmd -q verify` on Windows/JDK 24; also verified Java 11 is rejected by Enforcer. |
| BUG-002 | S1 | Log redaction | Inline secrets in message text remained visible after an early redaction implementation. | The regex replacement preserved its captured secret value as well as the key prefix. | Replacement now preserves only the field prefix and inserts `[REDACTED]`; value thresholds use UTF-8 byte length. | `RedactionTest`: rendered output contains no token, password, account, cookie, or oversized base64 value. |
| BUG-004 | S2 | Observability / traces | Every trace export from the running reference container failed with `ConnectException` to `tempo:4318`, and Tempo's API returned 404 for live trace ids. | `deploy/observability/tempo/tempo.yml` declared `protocols: http:` with no `endpoint`, so Tempo never opened an OTLP HTTP listener; the compose port mapping existed but nothing listened. | Set explicit `http.endpoint: 0.0.0.0:4318` and `grpc.endpoint: 0.0.0.0:4317`. | S024 G0 trace drill: Tempo `/api/traces/{id}` returns the gateway + reference + DB spans. |
| BUG-005 | S2 | Observability / metrics | `/actuator/prometheus` returned 404 in the reference service even though `management.endpoints.web.exposure.include` listed `prometheus`, and all baseline alert rules were therefore unevaluable. | `platform-observability` never depended on `micrometer-registry-prometheus`, so no Prometheus meter registry or endpoint existed. | Added `micrometer-registry-prometheus` to `platform-observability`. | S024 alert drill: Prometheus scrapes `reference-service` and `High5xxErrorRate` fires. |
| BUG-003 | S4 | Static analysis | The repository-wide Checkstyle gate found unused imports in `ErrorEnvelopeTest`, `CorrelationIdFilter`, and `Bucket4jRateLimiterTest`, plus four overlong JSON fixture lines in `EventEnvelopeTest`. | Stale imports and compressed JSON fixtures were not checked before the gate was introduced. | Removed the unused imports and wrapped fixture literals without changing their values. | `maven-checkstyle-plugin:check` in the reactor `verify` lifecycle. |

---

## 4. Severity guide

| Sev | Example | Handling |
|---|---|---|
| S1 | double settlement, oversell, payout twice, cross-tenant data leak, secret in a log | stop other work; fix or feature-flag off before the phase gate |
| S2 | an endpoint returns the wrong status/shape, an event is lost | fix before the phase gate |
| S3 | validation message differs, ordering unstable but documented | fix in the phase, or log debt with a repayment phase |
| S4 | formatting, naming, docs wording | batch; never mixed into a functional commit |

---

*Defect history is how a team stops repeating itself. An empty register after many sessions means nobody is looking.*
