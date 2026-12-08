# ENGINEERING_STANDARDS.md

> **Status:** NORMATIVE — mandatory for every line of code merged into this repository.
> **Version:** 1.0 · **Owner:** Software Engineering Lead · **Enforced by:** quality gates in [`docs/quality/QUALITY_GATES.md`](docs/quality/QUALITY_GATES.md)
> **Prerequisite reading:** [`AGENTS.md`](AGENTS.md) · **Specification:** [`spring-boot-microservices-migration.md`](spring-boot-microservices-migration.md) §19–§23

Every rule below is either **MUST** (gate failure if violated) or **SHOULD** (requires a stated reason in the PR/report to deviate). There are no silent exceptions. An exception is granted only by an ADR, and only for a rule marked SHOULD unless the ADR explicitly amends this file.

---

## 1. Non-negotiable engineering principles

| # | Principle | Consequence in this codebase |
|---|---|---|
| P-1 | **Bounded contexts are real** | A service owns its data and exposes behaviour. It never exposes tables, entities or repositories. |
| P-2 | **Database per service** | Separate schema, separate role, zero cross-schema grants. Cross-service reads go through APIs or events. |
| P-3 | **Correctness before convenience** | The invariants in §19.3 (money, stock, lifecycle, payout, tokens) are implemented once, in one named place, and tested exhaustively. |
| P-4 | **Explicit over implicit** | No hidden defaults for money, time, IDs, roles or security. No reflection-based magic where a mapper can be explicit. |
| P-5 | **Fail closed on security, fail open on enrichment** | Missing auth config fails startup. A broken recommendation widget degrades a page; it never fails checkout. |
| P-6 | **Idempotent by construction** | Every retryable mutation, every consumer, every relay. |
| P-7 | **Observable by construction** | Every service ships logs, metrics, traces, health probes and alerts as part of the same change that creates it. |
| P-8 | **Reversible change** | Migration and deploy must be undoable: expand/contract schema, immutable images, gateway weight rollback. |
| P-9 | **Documentation is code** | Docs live in the repository, are versioned with the code, and change in the same commit as the behaviour they describe. |
| P-10 | **Small, verifiable steps** | One endpoint or one rule per commit, each with its tests, each leaving the build green. |

### 1.1 Architecture rules (MUST)

- **AR-1** No service may read or write another service's tables. No shared database user across services.
- **AR-2** No synchronous call inside a `@Transactional` write path, except documented compensable steps (stock reserve/release keyed by `orderId`). Its compensation MUST ship in the same change.
- **AR-3** Every remote call MUST have a connect timeout, a read timeout, a circuit breaker and a documented degraded behaviour.
- **AR-4** Side effects (email, notifications, search indexing, analytics, payout accrual, rating aggregates) MUST be event-driven, not inline in the request path.
- **AR-5** Cross-tenant access returns `404`. `403` is reserved for role failures on endpoints that legitimately exist for the caller.
- **AR-6** Events are facts in past tense, minimal (ids plus the facts needed to react), never full aggregate snapshots.
- **AR-7** No service stores another service's mutable entity as a foreign key. Store the id plus an immutable snapshot of the fields needed to render history (order lines, payout lines, slide store names).
- **AR-8** Shared libraries (`platform-*`) stay thin: no domain logic, no business events, no service-specific configuration.

### 1.2 The four correctness units

These four pieces of logic carry essentially all the business risk. They MUST live in isolated, pure, unit-testable classes with 100% branch coverage, and MUST NOT be duplicated anywhere else.

| Unit | Home | Rules |
|---|---|---|
| `OrderStateMachine` | order-service `domain/` | §19.4 order table; actor-aware; no "admin bypasses everything" |
| Pricing: `DeliveryFee`, cart/order totals | cart + order `domain/` | BR-01…BR-07 |
| `CommissionCalculator` / payout ledger math | payout-service `domain/` | BR-19…BR-28 |
| Stock reservation (`StockReserver`) | catalog-service `domain/` | BR-08…BR-12 |

If you find yourself re-implementing any of them elsewhere (a report, a dashboard, an admin view), you must call the owning service or consume its events instead.

---

## 2. Module structure and layering

### 2.1 Recorded structure decision (resolves a spec inconsistency)

Spec §11.3 proposes package-by-feature (`product/ProductController.java`); spec §23.3 — which is normative — prescribes a layer-first skeleton under package root `dev.khmercraft.<service>`:

```text
services/<name>-service/
├── pom.xml
├── Dockerfile
└── src/main/java/dev/khmercraft/<name>/
    ├── <Name>Application.java
    ├── api/            # controllers, request/response DTOs, error mapping
    ├── domain/         # entities, enums, value objects, policies, domain exceptions
    ├── repo/           # Spring Data repositories
    ├── service/        # use cases, @Transactional boundaries
    ├── event/          # outbox writers, consumers, listeners
    └── config/         # security, clients, properties, OpenAPI, Jackson
└── src/main/resources/
    ├── application.yml
    ├── application-<profile>.yml
    └── db/migration/V<n>__description.sql
```

**Resolution (ADR-0017):** use the §23.3 skeleton as the top level, and inside `domain/`, `service/`, `repo/` and `api/` group by aggregate:

```text
service/
├── order/OrderService.java
├── order/CustomerQueryService.java
└── payout/PayoutService.java
```

A service with a single aggregate MAY omit the sub-package. Never create a `utils/` or `common/` package inside a service; if something is shared, it belongs in `platform-common` and is reviewed as a platform change.

### 2.2 Layer rules (MUST)

- **Controller (`api/`)** — HTTP only: bind, validate, authorise at the route level, delegate, map to a DTO, return the exact status. No business logic, no repository access, no transaction.
- **Application service (`service/`)** — orchestration, transaction boundary, invariant enforcement, event publication, idempotency. `@Transactional` lives **only** here.
- **Domain (`domain/`)** — entities, enums, value objects, policies, domain exceptions. No Spring annotations, no HTTP, no JSON, no repositories.
- **Repository (`repo/`)** — Spring Data interfaces; custom queries via `@Query` or `Specification`. No string-concatenated SQL, ever.
- **Event (`event/`)** — outbox writes and consumers. Consumers are idempotent and translate events into service calls; they never contain business rules.
- **Config (`config/`)** — beans, security chain, clients, `@ConfigurationProperties`, OpenAPI. No business logic.

### 2.3 Dependency direction

`api → service → domain ← repo`, with `event` depending on `service`. The domain layer MUST NOT depend on any other layer. Enforce with ArchUnit tests (`architecture/` test package, one class per service).

---

## 3. Java and Spring standards

- **Java 21** (records, sealed types, pattern matching, `var`, text blocks). Enforcer fails the build below 21.
- **Constructor injection only.** No `@Autowired` on fields, no `@Autowired` on constructors of single-constructor classes (implicit injection).
- **DTOs are `record`s.** Entities are classes. Entities MUST NOT leak into `api/` — mapping is explicit (MapStruct generated, or hand-written for complex snapshots).
- **No `null` at API boundaries.** Use `Optional` in repositories, non-null collections (`List.of()`), and explicit `@Nullable` documentation inside the domain. Never return `null` for a collection or pagination body.
- **Immutability by default.** Records for values, `final` fields, defensive copies for collections returned by entities (`List.copyOf`).
- **Lombok is optional and constrained:** `@Getter`, `@Builder`, `@RequiredArgsConstructor` on entities/builders only. Never `@Data`, `@EqualsAndHashCode` or `@ToString` on JPA entities (equals/hashCode semantics on a mutable entity with a generated id are a defect). No Lombok in DTOs — they are records.
- **No `@Scheduled` without a lock.** Multi-instance safe jobs use ShedLock or a database advisory lock; the lock key is documented in the class Javadoc.
- **Configuration via `@ConfigurationProperties` + `@Validated`.** No scattered `@Value` for grouped settings, no defaults for security-critical values (A-17).
- **Profiles:** `local`, `dev`, `test`, `staging`, `prod`. Profile-gated endpoints (`/simulate`, Swagger) MUST be absent (`404`) outside their profile — not merely undocumented.
- **Startup must be honest:** if the service cannot satisfy its invariants (missing signing key, missing merchant id in the payment service), it fails to start rather than degrading silently.
- **Graceful shutdown** (`server.shutdown: graceful`) and readiness that reflects real dependency state.

### 3.1 Banned in code (build or review failure)

| Banned | Why | Use instead |
|---|---|---|
| `double` / `float` for money or rates | rounding drift, silent cent loss | `BigDecimal` + `NUMERIC(14,2)` |
| `String` concatenation into SQL/JPQL | injection | `@Query` parameters, `Specification` |
| `ddl-auto: update/create` | schema drift | Flyway |
| `open-in-view: true` | lazy loading in the view layer, connection held for the whole request | explicit fetch plans / projections |
| H2 for persistence tests | hides partial indexes, JSONB, `ON CONFLICT` | Testcontainers Postgres |
| `System.currentTimeMillis()` / `new Date()` in domain logic | untestable | injected `Clock` |
| `UUID.randomUUID()` for entity ids | non-time-ordered, poor index locality | `IdGenerator` (UUIDv7) from `platform-common` |
| `Thread.sleep` in tests or retries | flakiness / hidden latency | Awaitility, bounded retry, virtual clock |
| Catching `Exception` and returning 200 | hides defects | typed exceptions + global handler |
| `e.printStackTrace()` / `System.out` | unstructured, unredacted | SLF4J with the JSON encoder |
| Logging a token, password, hash, full account number or payload > 4 KB | security | redaction + ids only |
| Returning an entity from a controller | leaks internals, lazy-loading hazards | response DTO |
| Base64 media in a response or a database column | the defect this migration removes | media id + CDN URL |
| Cross-service `@ManyToOne` / shared entity classes | couples schemas | id field + snapshot |
| `@Transactional` on a controller or repository | wrong boundary | application service only |
| Disabling a failing test, `@Disabled` without a ticket | hides regressions | fix it, or delete it and log debt |
| Feature flags defaulted on | unreviewed exposure | default off |
| `git commit -m "fix"` / bulk reformat commits | unreviewable history | one logical change per commit |

---

## 4. Naming conventions

| Element | Convention | Example |
|---|---|---|
| Package root | `dev.khmercraft.<service>` | `dev.khmercraft.order` |
| Controller | `<Aggregate>Controller` | `OrderController` |
| Application service | `<Aggregate>Service`, query side `<X>QueryService` | `OrderService`, `SellerOrderQueryService` |
| Repository | `<Aggregate>Repository` | `OrderRepository` |
| Entity | singular noun | `Order`, `OrderItem` |
| Value object | descriptive noun | `Money`, `OrderNumber`, `Slug` |
| Policy | behaviour-named | `OrderStateMachine`, `CommissionCalculator`, `SlidePricer`, `DeliveryFee` |
| Request DTO | `Create<X>Request`, `Update<X>Request`, `<X>Query` | `CreateOrderRequest` |
| Response DTO | `<X>Response`, `<X>Summary`, `<X>Page` | `OrderResponse`, `ProductSummary` |
| Event class | `<Aggregate><PastVerb>V1` | `OrderPlacedV1` |
| Event wire name | `domain.entity.verb.v1` | `order.placed.v1` |
| Domain exception | `<Reason>Exception` with a stable `code` | `InsufficientStockException` (`INSUFFICIENT_STOCK`) |
| Table | plural `snake_case` | `order_items` |
| Column | `snake_case` | `total_amount` |
| Constraint / index | `fk_`, `uq_`, `ix_`, `ck_` prefixes | `ix_order_items_seller` |
| Migration | `V<n>__<description>.sql` | `V3__create_order_items.sql` |
| Test | `<Class>Test` (unit), `<Class>IT` (integration), `<Feature>AcceptanceTest` | `OrderStateMachineTest` |

Configuration keys are `khmercraft.<area>.<setting>` (kebab-case). Environment variables mirror legacy names where they exist (spec Appendix B) so migration is mechanical.

---

## 5. API standards

### 5.1 Contract

- Each service exports OpenAPI 3.1 to `contracts/openapi/<service>.yaml`. The export is committed and diffed in CI (A-21).
- Legacy paths (`/auth`, `/api/products`, …) and `/api/v1` aliases both exist for every endpoint listed in §20. The alias is additive; the legacy shape is authoritative during migration.
- The endpoint contract — path, method, status code, field names, pagination keys, error codes — is **part of the specification**. Changing any of it requires a documented API change and an ADR if it affects clients.

### 5.2 Response shapes

- **Legacy paths:** reproduce the §19.6 shapes byte-for-byte in field names and types, including quirks (`image: null` with `hasImage: true`, `token` **and** `accessToken`, `products`/`orders` envelopes with `total,page,limit,totalPages`).
- **`/api/v1` paths:** RFC 9457 `ProblemDetail` for errors, `{items, page, limit, total, hasNext}` for collections. Never make `/api/v1` the only home of a legacy capability.
- **Money:** legacy paths keep the numeric legacy representation; `/api/v1` returns `{"amount":"12.50","currency":"USD"}` as a string-encoded decimal. Never a float, never a locale-formatted string.
- **Nullability:** the legacy contract's `null` vs absent distinction is preserved. `details` is omitted when empty (not `null`).

### 5.3 Errors

- One `GlobalExceptionHandler` per service. It selects the envelope by path (legacy vs `/api/v1`), never by `Accept` sniffing alone.
- Every failure carries a **stable upper-snake `code`** (`INSUFFICIENT_STOCK`, `ILLEGAL_TRANSITION`, `PRODUCT_NOT_FOUND`, …). Codes are part of the contract; they are never renamed or reused for a different meaning.
- Status codes follow §19.5 exactly: `400` malformed, `401` missing/invalid token, `403` wrong role, `404` missing **or not owned**, `409` domain conflict, `422` validation, `423` locked, `429` rate limited, `502`/`503` dependency failure.
- A `4xx` is never logged at `ERROR`. Stack traces never reach a response body.

### 5.4 Pagination, filtering, sorting

- `page` is **1-based** and `limit` defaults per endpoint (products 12, max 60). This matches the legacy Angular paginator (D12).
- Sort keys come from a closed whitelist mapped to fixed `ORDER BY` clauses; an unknown sort field is `400`. No dynamic SQL from user input.
- `limit` above the cap: `422`, never silent clamping, unless the legacy endpoint clamped (then preserve that and document it).
- Large feed endpoints SHOULD offer keyset pagination; they MUST never return an unbounded list.

### 5.5 Idempotency

- `Idempotency-Key` is **honoured** on every retryable money mutation (`POST /orders`, payment intents, payout creation, webhook handlers) and is **required** on the `/api/v1` surface. On legacy paths it stays optional throughout migration, because the Angular client does not send it (spec §9 feature 30) — the server must still be correct without it (unique `tran_id`, conditional stock update, `processed_events`).
- Implementation: `idempotency_keys` table (spec §21.2) with `(key, user_id, endpoint, request_hash)` and a TTL. Replay returns the stored response; conflicting payload returns `409`.

---

## 6. Persistence standards

- **Flyway only.** `spring.jpa.hibernate.ddl-auto: validate`. Migrations are forward-only and never edited after being applied anywhere.
- **Expand → migrate → contract** for destructive change: add nullable column + backfill + dual-write → switch reads → drop old column in a later release.
- **One aggregate per transaction.** Repository methods never open a transaction implicitly in a controller.
- **Optimistic locking** (`@Version`) on mutable aggregates (order, store, shift, payout, product). Conflicting update returns `409`, never a silent overwrite.
- **Stock changes** use a single conditional statement (`UPDATE … WHERE stock >= :qty AND status='ACTIVE'`); zero rows means `409 INSUFFICIENT_STOCK`. No read-then-write in application code.
- **Money columns** are `NUMERIC(14,2)`; counts are `INT`; ids are `UUID`; times are `TIMESTAMPTZ`; JSON is `JSONB` with a validated DTO.
- **Indexes** are created for the documented access patterns and named per §4. Partial unique indexes are the mechanism for business uniqueness (one open shift, one active payout line, one default address).
- **Queries:** prefer projections/`@EntityGraph` over N+1; `@Transactional(readOnly = true)` for reads; a statement timeout per service (`5s` default) so a runaway query cannot exhaust the pool.
- **Never** put business invariants only in the application layer when the database can enforce them (unique, check, partial unique). The database is the last line of defence.

---

## 7. Messaging standards

- Publish through the **outbox** in the same transaction; the relay publishes after commit with publisher confirms and marks `published_at`.
- Envelope: spec Appendix A (`id` UUIDv7, `type` `domain.entity.verb.v1`, `source`, `subject`, `time`, `traceparent`, `idempotencyKey`, `version`, `data`).
- Consumers: `processed_events(consumer_group, event_id)` de-duplication, manual ack, bounded retry with backoff, then DLQ (`dlq.<queue>`) with the failure reason.
- Unknown `type` is logged at `INFO` and skipped; a malformed known event is retried, then DLQ'd. A consumer never crashes the process on a poison message.
- Ordering is per partition key (`orderId`, `storeId`, `payoutId`) only. Never assume global order.
- Producer and consumer both validate payloads in tests against the JSON Schema in `contracts/asyncapi/`.

---

## 8. Validation standards

- Jakarta Bean Validation on every request DTO, mirroring §19.5 rules and messages where the legacy contract is observable.
- Custom validators for Khmer phone (`@KhmerPhone`, `+855` normalisation), slug, password strength, and same-site URL (`targetUrl` must match `/^\/(?!\/)/`).
- Reject unknown JSON fields where the legacy schema was `.strict()` (register, login, order, review). This is a mass-assignment control, not a style choice.
- Validation of files at the service boundary: MIME allowlist, byte size, dimensions; SVG rejected; EXIF stripped.
- Server-derived fields are stripped from input, not merely ignored — a request containing `sellerId`, `role`, `totalAmount` or `verifiedPurchase` must fail with `422` where the legacy contract rejected it.

---

## 9. Security standards

- **Tokens** (D4): RS256 access token, 15 min, claims `sub, role, ver, iss, aud, iat, exp, jti`; algorithm pinned on verification; `iss`/`aud`/`exp`/`ver` validated. Refresh token is opaque, hashed (SHA-256) in the database, rotating, with reuse detection that revokes the family.
- **`token_version`** is bumped on password change, reset and suspension; a mismatch yields `401 TOKEN_STALE` immediately.
- **Passwords:** BCrypt cost 12 (Argon2id permitted behind a rehash-on-login migration); 8–72 chars with lower+upper+digit; constant-time verification for unknown emails; lockout after 5 failures for 15 minutes.
- **Rate limiting** is Redis-backed at the gateway (IP for global, IP+email for credential endpoints, user id for checkout) returning `429` with `Retry-After`.
- **Authorisation is two-layer:** route role (`@PreAuthorize`) **and** resource ownership in the service. Route role alone is never sufficient.
- **Internal endpoints** live under `/internal/**`, are rejected at the gateway, and require a service identity (mTLS or short-lived internal token).
- **Headers/cookies:** `HttpOnly`, `Secure` in production, `SameSite=Strict` production / `Lax` dev, `Path=/`; HSTS, `nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer` on share pages.
- **Webhooks** are excluded from JWT auth but verified by signature/`check-transaction-2` and are idempotent; they always answer `200` so the provider stops retrying.
- **Auditing:** every admin mutation writes `admin_audit_log` with actor, action, before/after, reason, IP, user agent — in the same transaction.

Full posture: [`docs/architecture/SECURITY_ARCHITECTURE.md`](docs/architecture/SECURITY_ARCHITECTURE.md).

---

## 10. Observability standards

- **Structured JSON logs** outside `local`. Mandatory fields: `timestamp`, `level`, `service`, `traceId`, `spanId`, `userId`, `route`, `status`, `durationMs`, `code`.
- Log at boundaries: inbound request, outbound call, event publish, event consume. Never mid-calculation.
- **Redaction at the encoder** for `password`, `token`, `authorization`, `cookie`, `card`, `account_number`, and any value longer than 4 KB.
- Levels: `INFO` state changes and outbound calls, `WARN` retries/degraded paths, `ERROR` only for actionable failures.
- Every service exposes `/actuator/health/liveness` (no dependency checks), `/actuator/health/readiness` (dependency state), `/actuator/prometheus`.
- Tracing: W3C `traceparent` propagated through gateway, HTTP clients, and broker headers; span attributes include `order.id`, `store.id`, `payment.provider` — never PII.
- Every service ships **at least three alerts** with runbook links as part of the phase that introduces it. An alert without a runbook is deleted.

SLOs and dashboards: [`docs/architecture/OBSERVABILITY_AND_SLO.md`](docs/architecture/OBSERVABILITY_AND_SLO.md).

---

## 11. Performance standards

| Concern | Standard |
|---|---|
| Read latency | p95 < 400 ms for listing/search, < 300 ms for detail, < 800 ms for checkout, < 1 s seller dashboard |
| Response size | 24-item product page < 250 KB (gate); no base64 anywhere |
| Query count | No N+1: a list endpoint executes a bounded number of queries independent of page size |
| Paging | Every list endpoint is paginated and capped |
| Pools | Hikari sized against the database budget, documented in the runbook; total across services < `max_connections − 20%` |
| Indexes | Every filter/sort combination in §20 has a supporting index; verified with `EXPLAIN` in the PR that adds it |
| Caching | Only reference data with a short TTL and event-driven invalidation; never cache money or stock |
| Reporting | Heavy exports run as async jobs on a read replica; never inline in a request |
| Chatty calls | Batch internal lookups (`/internal/products/batch`), compose at the BFF, parallelise independent calls |

---

## 12. Testing standards

Summary table; full detail in [`docs/quality/TEST_STRATEGY.md`](docs/quality/TEST_STRATEGY.md).

| Layer | Share | Runs | Notes |
|---|---:|---|---|
| Unit | ~65% | every save/pre-commit | no Spring context |
| Slice (`@WebMvcTest`, `@DataJpaTest` + Testcontainers) | ~20% | every push | H2 banned |
| Integration (Testcontainers: Postgres, Rabbit, Redis) | ~10% | every PR | includes outbox and consumer idempotency |
| Contract (Pact / OpenAPI diff, AsyncAPI schema) | ~3% | every PR | breaking change needs a label + ADR |
| E2E (Playwright) | ~2% | nightly + pre-release | 7 critical journeys |

- **Coverage:** 80% line on `service`/`domain` packages; **100% branch** on the four correctness units (§1.2). Generated code, DTOs and config are excluded via JaCoCo configuration.
- **Mandatory per endpoint:** success, validation failure, cross-tenant `404`, role failure `403`.
- **Mandatory per consumer:** duplicate delivery changes state once.
- **Mandatory per money path:** a rounding test at the boundary and a duplicate-settlement test.
- **Forbidden:** tests that depend on execution order, shared mutable database state across classes, wall-clock waits, or production data.

---

## 13. Documentation standards

- Markdown in the repository, linked from [`docs/README.md`](docs/README.md). No wiki, no out-of-band docs.
- Every document declares **Status** (DRAFT / ACTIVE / NORMATIVE / SUPERSEDED), **Owner** and **last reviewed phase**.
- ADRs are immutable once accepted; a reversal is a new ADR that supersedes the old one.
- Diagrams live as Mermaid in the document that explains them.
- Update matrix: [`AGENTS.md`](AGENTS.md) §8. Documentation updates ship in the same change as the code (A-22).

---

## 14. Change discipline

- One logical change per commit. Message: `<phase>/<service>: <imperative summary> (<BR or endpoint ids>)`.
- A commit that changes behaviour and a commit that reformats code are never mixed.
- No unrelated refactoring inside a feature commit. Opportunistic cleanup goes to `TECH_DEBT.md` with a repayment phase.
- No mass reformatting of files you are not functionally changing.
- Reverts are done by reverting the commit, not by "fixing forward" inside a phase.
- A red build outranks new work; fixing it is always the next action.

---

## 15. Compliance

- This file and `AGENTS.md` are read at the start of every session; the session log records that they were read.
- Every phase gate re-reads this file and checks the codebase against §3.1 (banned practices) and §12 (tests).
- A violation found in review is fixed in the same PR, or logged in `TECH_DEBT.md` with an owner and a repayment phase — never left undocumented.
- Amendments to this file require an ADR referencing the rule being changed and the reason.

---

*End of ENGINEERING_STANDARDS.md. Deviations require an ADR; silent deviations are defects.*
