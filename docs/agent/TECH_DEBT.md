# Technical Debt Register

> **Status:** LIVE · **Owner:** current agent · **Rule:** accepted debt is recorded with an owner and a **repayment phase**. Debt that nobody owns is a defect wearing a disguise.

---

## 1. Entry format

| Field | Meaning |
|---|---|
| **ID** | `TD-nnn` |
| **Type** | `SHORTCUT`, `DEFERRED-FEATURE`, `DEFERRED-QUALITY`, `PLATFORM` |
| **Why accepted** | the constraint that forced it (scope, phase order, external dependency) |
| **Repayment phase** | the phase by which it must be gone, or `NEVER` with a reason |
| **Trigger** | the signal that makes repayment urgent |

`NEVER` is legitimate only for a decision that is genuinely out of scope (for example multi-currency). Everything else needs a phase.

---

## 2. Register

| ID | Type | Debt | Why accepted | Repayment phase | Trigger |
|---|---|---|---|---|---|
| TD-001 | DEFERRED-QUALITY | `TRACEABILITY.md` rows are mapped by service and phase but not yet verified feature-by-feature against a running system. | No code exists; a "verified" row would be a false claim. | Rows are completed as each phase closes (L5 in `DEFINITION_OF_DONE.md`). | Any phase gate. |
| TD-002 | DEFERRED-QUALITY | Runbook content starts as a template (symptom → dashboards → first checks → decision tree → escalation) for eight runbooks; only the structure is reviewable at P0. | No incidents, dashboards or alerts exist yet to write real steps against. | Filled and exercised in the phase that introduces each service; exercised end-to-end at G5. | First paging alert or G5, whichever is earlier. |
| TD-003 | SHORTCUT | Consumer-driven contract testing is deferred (OpenAPI diff + golden fixtures only) until the `order → catalog/cart/payment` pairs stabilise. | Pact broker infrastructure and provider verification are not justified before those contracts exist. | P6 (Q-01). | A breaking change reaching staging undetected, or P6. |
| TD-004 | DEFERRED-FEATURE | Discount `usage_count` never increments; cart/checkout do not redeem discount codes. | Redemption is a new rule set (stacking, proration, refund handling) and needs its own BRs and ADR. | Post-v1, or a new phase (Q-08). | Product asks for redemption. |
| TD-005 | DEFERRED-FEATURE | POS is online-only; no local queue or conflict resolution. | D15 — an offline POS needs its own design. | Post-v1 (Q-03). | A pilot store reports connectivity loss during trading hours. |
| TD-006 | SHORTCUT | `POST /promotions/slides/:id/pay` keeps the legacy "mark paid without charging" behaviour on the legacy path. | Client compatibility; the production flow settles through payment-service (BR-47). | P10 must ship the settled path; the legacy shortcut is sunset with the path (ADR-0003). | Any slide marked paid without a `payment.succeeded` reference in production. |
| TD-007 | PLATFORM | `inventory_reservations` and `order_sagas` tables are optional in v1; the recovery job may rely on outbox replay alone. | Spec §21.9 marks them optional; the orderId-keyed recovery path covers the failure. | P5, if the chaos test shows the replay path is insufficient. | A reservation leak found outside the recovery window. |
| TD-008 | PLATFORM | `share-service` renders noindex preview pages only; no rich social metadata pipeline. | Out of the §20 scope beyond the two preview endpoints. | Post-v1. | Marketing asks for OG image generation. |
| TD-009 | PLATFORM | [P0-T12 implemented] `platform-security` disables synchronizer-token CSRF; cookie-authenticated mutations now require matching `Origin`/`Referer` and request origin at the gateway. SameSite remains defense in depth. | Repaid by `GatewaySecurityHeadersFilter`; keep the regression test and revalidate with P1 cookie mutations. | Recheck during P1 auth endpoint work. | Any P1 state-changing endpoint reachable with only the `khmercraft_access` cookie. |
| TD-010 | DEFERRED-QUALITY | No AsyncAPI document or JSON Schema exists for the Appendix A envelope, so producer/consumer schema validation tests (ENGINEERING_STANDARDS §7) are not yet possible. `platform-messaging` enforces the envelope in code and tests. | `contracts/asyncapi/` is empty and P0 publishes no business event; a schema with no producer would be untested. | P1 — first business event (`user.registered.v1`) ships with the envelope schema, its payload schema and the producer/consumer validation tests. | First event published by any service. |
| TD-011 | PLATFORM | The reference image ships two `CRITICAL` Spring Framework advisories, `CVE-2026-47884` (`XsltView` path limitation) and `CVE-2026-47890` (SSE stream corruption), waived under ADR-0021 until 2027-06-30. | Both affect `spring-webmvc` `>= 6.2.0, <= 6.2.19` with no `first_patched_version` on the 6.2 line (Q-37a); the only fix is Spring Framework 7.0.9 / Boot 4.2, and Q-37 mandates Boot 3.5.x. The affected features are absent from the codebase today. | P13, before G6: adopt Spring Boot 4.x through its own ADR and delete the waiver entries in the same change. | Any `XsltView`, `SseEmitter`, `text/event-stream` or view-resolver usage reaching a service; a Boot 3.5 patch shipping these fixes; or the 2027-06-30 waiver expiry, whichever is first. |

---

## 3. Review cadence

- **Every phase gate:** each `TD` whose repayment phase is the phase being closed must be closed or re-owned with a written reason.
- **Every release:** the list is read aloud in the release review; unpaid debt in a money path blocks the release.

---

*A debt register that only grows is a wish list. One that shrinks at each gate is engineering.*
