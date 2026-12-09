# Open Questions and Applied Defaults

> **Status:** ACTIVE · **Owner:** Engineering Lead · **Last reviewed:** P0 planning
> **Rule (AGENTS.md §10):** never guess silently. Every ambiguity gets an entry here with the default that was applied, so the build never blocks and the decision is never hidden in code.

---

## 1. How entries work

| Field | Meaning |
|---|---|
| **ID** | `Q-nn`, stable, never reused |
| **Question** | the ambiguity, phrased so a human can answer it |
| **Default applied** | what the implementer did in the meantime |
| **Owner** | who can decide |
| **Phase** | when it must be decided at the latest |
| **State** | `OPEN`, `ANSWERED` (with the answer recorded), `RESOLVED-BY-ADR`, `WONTFIX` |

A question that is answered permanently becomes an ADR and its state becomes `RESOLVED-BY-ADR`. Questions that expire without being answered keep their default, and the default is treated as the decision.

---

## 2. Open questions

| ID | Question | Default applied | Owner | Decide by | State |
|---|---|---|---|---|---|
| Q-01 | Contract testing tool: Pact broker, or OpenAPI diff only? Pact catches more but needs broker infrastructure and provider verification in CI for every consumer. | OpenAPI diff + golden fixtures from P0; add Pact for `order → catalog/cart/payment` when those three pairs stabilise (P6). | Architecture | P6 | OPEN |
| Q-02 | Frontend scope: does this project fund the screens for the 14 new endpoints (wishlist, address book, admin moderation, buyer notifications), or do they ship API-only first? | API-first. Frontend screens tracked as a separate workstream and never block a phase gate. | Product | P12 | OPEN |
| Q-03 | POS offline behaviour: does v1 need a local queue and conflict resolution? | Online-only (ADR-0015 / D15). Commands are idempotent and timestamped so offline can be added later. | Product | P11 | OPEN |
| Q-04 | `GET /api/orders/my-orders` validates `status` but the legacy query does not filter on it. Preserve the quirk or fix it? | **Fix it** (filter by status). A validated-but-ignored parameter is a defect; the Angular client only sends valid values, so filtering is invisible to it. Document in the OpenAPI description. | Order owner | P5 | OPEN |
| Q-05 | POS orders: §6.2 puts POS fields on `orders` (`channel = POS`), while §21.4 defines separate `pos_orders` tables. Which is authoritative? | **`pos_orders` owned by pos-service** (§21.4), because the table has POS-specific columns (shift, register, void, change due) that do not belong in the marketplace order aggregate. pos-service calls catalog for stock and emits `pos.sale.completed.v1`; it does **not** write `orders`. Marketplace `orders` keep the `POS_*` payment-method enum values only for historical rows migrated from the legacy system. | Architecture | P11 | OPEN |
| Q-06 | Reviews: single `seller_response` column (as in §6.2 and the §20.6 contract) or a `review_replies` table (§5.9 "future multi-reply")? | **Single `seller_response` column** for v1, matching the client contract (`sellerResponse` field, `409 ALREADY_REPLIED`). `review_replies`/`review_flags` tables are created only if multi-reply or flag history is actually needed — flags are represented by `is_flagged` plus the admin audit log. | Review owner | P8 | OPEN |
| Q-07 | `store_followers` table exists in §21.8 but the legacy UI has no follow button. | **Do not create the table** until a follow feature exists. "Leave it unused rather than inventing UI" is read as "do not build the schema either". | Store owner | P7 | OPEN |
| Q-08 | Discount codes exist and are manageable, but cart/checkout do not redeem them (spec §2.4 note). Build redemption? | **No redemption in v1.** CRUD + read-time status only; `usage_count` never increments. Redemption is a new business rule set (stacking, proration, refund handling) and needs its own BRs and ADR. | Product | P10 | OPEN |
| Q-09 | `POST /promotions/slides/:id/pay` in the legacy API marks a slide paid without charging. Preserve or charge? | **Preserve on the legacy path** (client compatibility), but the production flow must settle through payment-service before `isPaid` is set (BR-47). A deployment that ships only the legacy behaviour must be non-production and is recorded in `TECH_DEBT.md`. | Promotion owner | P10 | OPEN |
| Q-10 | `analytics-service` tables `fact_payments`, `fact_users`, `admin_read_models`, `platform_content`, `notification_preferences`, `disputes`, `dispute_notes` are named but their columns are not fully specified. | Create **only** the columns required by the endpoints in `PHASE-P12.md`; record the final column set in `DATA_MODEL.md` during P12. Do not create a table with no consuming endpoint. | Analytics/Admin owners | P12 | OPEN |
| Q-11 | Payment methods `ABA_DEMO` and `STRIPE_SANDBOX` appear in the enum. | Retained as enum values **for historical orders only**; never offered at checkout, never accepted as a new `paymentMethod` from a client. | Payment owner | P6 | OPEN |
| Q-12 | Guest carts: the legacy client keeps the cart in `localStorage` and reconciles on sign-in. Add server-side guest carts? | **No.** Keep client-side guest cart and reconcile on login. Server-side guest carts need a `guest_id`, a merge endpoint and a cleanup job — a new feature, not parity. | Cart owner | P4 | OPEN |
| Q-13 | Wishlist merge semantics on login (which side wins, and the cap). | Merge is additive, capped at 200 ids (§20.16), unknown/archived products skipped silently, and it is idempotent. | Auth owner | P1 | OPEN |
| Q-14 | Exact rate-limit numbers per endpoint beyond the §8.6 table. | Use §8.6 as written; any endpoint not listed uses the global limit. Changing a number is configuration, not code. | SRE | P0 | OPEN |
| Q-15 | Who owns `/api/sellers` (the directory) — store or catalog? | **store-service** (it lists stores). `/api/products` is catalog. The legacy naming is misleading; the gateway table in `API_CONTRACT_STRATEGY.md` §4 is authoritative. | Architecture | P3 | OPEN |
| Q-16 | Should the notification stream be SSE, WebSocket or polling? | **SSE** with a 25 s heartbeat plus a 60 s polling fallback (§20.16). WebSocket is out of scope. | Notification owner | P12 | OPEN |
| Q-17 | Report export format and delivery. | CSV/XLSX generated as an async job, stored in object storage, delivered by expiring signed URL (§21.6 `report_jobs`). Folder naming and retention to be recorded in P12. | Analytics owner | P12 | OPEN |
| Q-18 | Are the spec's §6.2 and §21 DDL to be applied verbatim? | Yes, **with the §21.1 corrections applied in full**: `payout_lines.status` + partial unique index, explicit product `CHECK` constraints, no `unit_price` on `cart_items`, the shared `KC-` order-number generator across `orders`/`pos_orders`, and the added `support_cases` columns. The corrections win over the original DDL. | Architecture | P0 | OPEN |
| Q-23 | §22.1 lists the P12 exit criteria as `ADMIN-1…ADMIN-8`, but §22.2 defines only `ADMIN-1…ADMIN-7`. Which is authoritative? | **Seven ids.** §22.2 is the test catalog and each row is one automated test; §22.1's range is a summary. P12 closes on `ADMIN-1…ADMIN-7`. | Architecture | P12 | OPEN |
| Q-24 | §22.1 lists the P10 exit criteria as `PROMO-1…PROMO-8`, but §22.2 defines eleven promotion ids, three of which cover seller discounts that are in P10's scope. | **All eleven.** `PROMO-9…PROMO-11` (discount defaults, read-time `EXPIRED`, foreign-discount `404`) are in scope for P10; the §22.1 range is a summary and §22.2 is the catalog. | Architecture | P10 | OPEN |
| Q-25 | `SEC-2` expects `429` at "61 requests/min" on login, while §8.6 sets the login limit at **5 / 15 min** per IP+email and offers no per-minute limit. The two cannot both be tested as written. | Implement §8.6 verbatim (5 / 15 min per IP+email, plus the lockout after 5 failures). The `SEC-2` test asserts `429` on the first request beyond the **documented** limit, and the rate-limit group is enriched with a per-minute ceiling only if SRE decides one is needed (Q-14). | SRE + Security | P1 | OPEN |
| Q-26 | `POST /auth/register-seller` must create both a user and a store, but `A-5`/`AR-1` forbid auth-service writing store data, and store-service does not exist until P3. How is the single logical operation split? | **auth-service creates the `SELLER` user and starts the session; it emits `user.registered.v1` with a seller intent. `store-service` consumes it and creates the draft store.** `AUTH-12`'s session/role assertions run in P1; its store-row assertion is re-run in P3 once store-service exists. No synchronous cross-service call, no stub service. | Architecture | P3 | OPEN |
| Q-27 | What does "permissive while no auth service exists" (P0-T5) mean for an invalid token, and does it change after P1? A strict resource server would `401` a guest whose browser still sends a legacy or expired `khmercraft_access` cookie, even on public catalog routes. | **Unverifiable tokens are ignored, not rejected:** the request continues anonymously. Public routes answer normally; routes needing a caller (`@RequireRole`, `CurrentUser`) return `401 INVALID_CREDENTIALS`. The HTTP layer is `permitAll`; authorisation is per-endpoint method security. Revisit at P1 whether to default-deny at the HTTP layer once every service declares its public routes. `TODO(decision)` in `PermissiveAccessTokenFilter`. | Security + Architecture | P1 | OPEN |
| Q-28 | Which stable `code` do the platform-level `401` (no/invalid access token) and `403` (authenticated, wrong role) carry? §19.5 defines none. `API_CONTRACT_STRATEGY` §4 lists `INVALID_CREDENTIALS` under "no/invalid token" but has no wrong-role code. | **`401` → `INVALID_CREDENTIALS`** (the documented code). **`403` → new `ErrorCode.FORBIDDEN`** (additive; `ACCOUNT_INACTIVE`/`EMAIL_NOT_VERIFIED` would mislead the client). If the legacy client expects other codes, rename before P1 ships any role-guarded route. `TODO(decision)` in `SecurityErrorResponseWriter`. | API owner | P1 | OPEN |
| Q-29 | When a request carries both `Authorization: Bearer` and the `khmercraft_access` cookie, which wins? The spec says both are accepted but gives no precedence. Legacy middleware is not in the repo to check. | **The `Authorization` header wins**; the cookie is the fallback. An explicit header is a deliberate client choice, and a stale browser cookie must not override it. `TODO(decision)` in `AccessTokenResolver`. | Security | P1 | OPEN |
| Q-30 | What are the `iss`/`aud` values? §8.1 shows `khmer-craft-auth`/`khmer-craft-web`; Appendix B shows defaults `khmercraft-auth`/`khmercraft-web`. | **No default in code:** `khmercraft.security.jwt.issuer`/`audience` are required per environment (A-17, SECURITY_ARCHITECTURE §8). Dev config uses the Appendix B values with an environment suffix decided by auth-service in P1. | Security | P1 | OPEN |
| Q-31 | `processed_events` shape and location: §6.2 (order-service sketch) keys it on `event_id` alone with a `consumer` column; §21.2 (normative) says consumers dedupe on `(consumer_group, event_id)` but gives no DDL. Also, §21.2 says "create in every service schema" without saying who owns the migration. | **`PRIMARY KEY (consumer_group, event_id)`** (§21.2 wins; lets two consumer groups in one service each process an event). The three shared tables ship once as platform-owned Flyway `V1` in `platform-messaging` (`db/platform`); services start at `V2`. No per-service copy, so no drift; Flyway checksums catch edits. | Architecture | P1 (first service) | OPEN |
| Q-32 | ENGINEERING_STANDARDS §7 says consumers use "manual ack". Spring AMQP `MANUAL` mode bypasses its retry/recoverer support. | **Container `AUTO` ack:** the message is acknowledged only after the listener returns, which is after the dedupe+handle transaction commits. That gives the same guarantee as manual ack (never ack before commit) and keeps bounded retry → DLQ declarative. A failed ack after commit causes a redelivery that dedupe absorbs. | Engineering Lead | P1 | OPEN |
| Q-33 | Which local S3-compatible object store replaces `minio/minio`, whose community images are no longer published (ISS-010)? D11 locks "S3-compatible object storage", not MinIO itself. | **None applied yet; needs a human choice.** Options: (a) `pgsty/minio` (third-party rebuild of MinIO; drop-in, same env vars and health endpoints; supply-chain trust in a community builder); (b) `rustfs/rustfs` (independent Apache-2.0 S3-compatible server, actively released; different env vars); (c) build MinIO from source into our own image. Whichever is chosen is pinned by digest. | Platform / SRE + user | Before P7; for G0 | ANSWERED 2026-12-07 (user): **`pgsty/minio:RELEASE.2026-08-04T00-00-00Z`**, pinned `@sha256:b6bfe7239bfc83fb90d31612d9704d86039dd714f7904b3f1ad68f211e602372`; in compose since S009. Revisit if the builder stops publishing. |
| Q-34 | The spec requires one schema and role per service but does not define their physical names. | Default: use normalized service slugs as schemas (`api_gateway`) and prefix login roles with `svc_` (`svc_api_gateway`). | Architecture | P0 / G0 | OPEN |
| Q-35 | The spec requires the total service connection pool to remain at least 20% below `max_connections`, but gives no individual service limit. | Default: `max_connections=100`; `CONNECTION LIMIT 4` for each of 19 service roles (76 total maximum), leaving 24 slots (20 reserved + 4 additional headroom). Recalculate if service count or server limit changes. | SRE | P0 / G0 | OPEN |
| Q-36 | Should the Config Server use a dedicated configuration repository or a directory in the application repository? | Default: local development uses the workspace Git repository with `deploy/config-repo` as the search path; shared environments may set `CONFIG_REPO_URI` to a separate read-only Git repository. Only non-secret configuration is stored in Git. Revisit before the first shared environment deploy. | Platform / SRE | P0 / G0 | OPEN |
| Q-38 | `user.registered.v1` carries a `locale` (§19.8), but the register request has no locale field (§19.5) and `users` has no locale column yet. Which locale does a new registration publish? | **`en`** — the default of `email_templates.locale` (§21.7) and the platform default per A8. Revisit when `PATCH /api/auth/me` adds the locale column (P1-T12); existing rows keep `en`. | Auth owner | P1-T12 | OPEN |
| Q-39 | §20.1 documents `503 EMAIL_NOT_CONFIGURED` on register, but email delivery is asynchronous through `notification-service` (P1-T17), so auth-service cannot observe delivery when it responds. How should a missing mail configuration surface? | **Emit `email.requested.v1` (template `verify-email`, variables `name`/`code`/`expiresInMinutes`) and return `201`; do not fail registration while delivery is async.** If a deployment cannot configure mail, the notification consumer/DLQ is the observable failure, not the API. Revisit the 503 when T17 lands. | Auth + Notification owners | P1-T17 | OPEN |
| Q-37 | T14's fail-closed Trivy scan finds critical Spring Framework advisories in the spec-mandated Spring Boot 3.5.x line. Should the architecture remain on Boot 3.5.x and hold the PR until a supported patch policy is available, or should the normative platform baseline move to a supported Spring Boot 4.x line through an ADR and a scoped migration? | **User decision (2026-12-08): retain the normative Boot 3.5.x baseline and keep T14 unmerged while the high/critical scan fails. Do not suppress findings or introduce a major-version change.** The scan reports 7 critical and 27 high findings; the public upstream fixed release for the Spring Framework advisories is 7.0.9, used by Boot 4.2. Compatible patch overrides (Jackson, pgJDBC, RabbitMQ client, Tomcat, Netty 4.1.139.Final) removed the OS and Netty findings, so the scan is down to these two Spring advisories and the remaining blocker is this Boot-line decision alone (S019). | User + Engineering Lead | P0 / before T14 merge | RESOLVED-BY-ADR-0021 — baseline retained (2026-12-08) and the two ids waived under ADR-0021 (2026-12-09) |

### Q-37a — Evidence that no 6.2 fix exists (S019, 2026-12-09)

Verified from `api.github.com/advisories`, not from the scanner's summary column:

| CVE | GHSA | Affected 6.2 range | `first_patched_version` on 6.2 | Fixed only in | Affected code path |
|---|---|---|---|---|---|
| `CVE-2026-47884` | `GHSA-pc63-qcmh-9cmg` | `>= 6.2.0, <= 6.2.19` | `null` (never patched) | 7.0.9 (`7.0.0–7.0.8` also vulnerable) | `XsltView` rendering under a `/**` mapping → SSRF/RCE; CVSS 9.8 |
| `CVE-2026-47890` | `GHSA-j9f9-w8pj-32f8` | `>= 6.2.0, <= 6.2.19` | `null` (never patched) | 7.0.9 (`7.0.0–7.0.8` also vulnerable) | SSE with view fragments → stream corruption; CVSS 9.8 |

- Maven Central has no `spring-core` `6.2.20` or `6.2.21` (both 404), so `6.2.19` is the final 6.2 release. The 6.2 line is closed; a version override inside Boot 3.5 cannot clear these findings.
- Exposure in this repository at P0: `reference-service` is the only servlet app and its sole web surface is `ReferencePingController` (`@RestController`). Grep finds no `XsltView`, no `SseEmitter`, no `text/event-stream`, and no view resolver. The vulnerable features are unreachable today, but the gate is version-based and fails closed.

**Options for the human decision.** T14 cannot go green on Boot 3.5 while this gate is fail-closed, so one of these is required:

1. **Move to Spring Boot 4.x** through an ADR and a scoped migration. Clears both CVEs at the root, but is a major-version change to the normative baseline, which Q-37 forbade.
2. **Accept the risk with a documented, scoped exception** — keep Boot 3.5, keep the scan fail-closed for everything else, and record an approved, time-boxed waiver for exactly these two CVE ids with the unreachable-feature justification above and a repayment phase. This is the only route that unblocks T14 without touching the baseline, and it needs an explicit human approval because Q-37 banned suppression.
3. **Stay blocked** — T14 and P0 remain open, G0 unmet, and P1 cannot start.

Option 2 is the only one that satisfies both "keep Boot 3.5" and "merge T14"; it still needs the user's approval because it is a waiver, not a fix.

**Answer (2026-12-09): option 2.** The user approved the scoped waiver. Implemented as [ADR-0021](../decisions/ADR-0021-scoped-vulnerability-waiver.md), `deploy/ci/trivy-waivers.txt` (both ids, `exp:2027-06-30`) and `TECH_DEBT.md` TD-011 with repayment phase P13. The gate keeps `exit-code: 1`, `severity: HIGH,CRITICAL` and `ignore-unfixed: false`, a guard step rejects any waiver outside the ADR, and an unrestricted report pass prints the waived findings on every run. The Boot 3.5 baseline is unchanged.

---

## 3. Questions resolved during planning

| ID | Question | Resolution |
|---|---|---|
| Q-19 | §11.3 (package-by-feature) vs §23.3 (layer-first) module structure | `RESOLVED-BY-ADR` — [ADR-0017](ADR-0017-service-module-structure.md) |
| Q-20 | §10 six phases vs §22.1 fourteen phases | `RESOLVED-BY-ADR` — [ADR-0018](ADR-0018-phase-plan-reconciliation.md) |
| Q-21 | How to select legacy vs `/api/v1` error envelope deterministically | `RESOLVED-BY-ADR` — [ADR-0019](ADR-0019-dual-error-envelope.md) |
| Q-22 | `com.khmercraft` vs `dev.khmercraft` Java package root | `RESOLVED` — `dev.khmercraft` (spec §23.3 is normative); Maven groupId stays `com.khmercraft` |

---

## 4. Answering a question

1. Decide with the named owner; record the answer in the **State** column as `ANSWERED: <answer>` with the date.
2. If the answer changes behaviour beyond the applied default, open the affected phase file, add the work, and note it in `PROGRESS.md`.
3. If the answer is permanent and structural, write an ADR and set the state to `RESOLVED-BY-ADR`.
4. Remove the corresponding `TODO(decision)` comments from the code in the same change.

---

*Every `TODO(decision)` in the codebase must have a Q-id here. A `TODO` without a question is an undocumented guess and fails review.*
