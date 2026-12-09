# Observability and SLOs

> **Status:** ACTIVE · **Owner:** SRE + Architecture · **Last reviewed:** P0 planning
> **Source:** spec §13, §12.9 · Normative on conflict: spec §19–§23
> **Rule:** a service is not "done" until it ships logs, metrics, traces, probes, three alerts and a runbook ([`../ops/RUNBOOK_INDEX.md`](../ops/RUNBOOK_INDEX.md)).

---

## 1. What we must be able to answer

| Question | Where it is answered |
|---|---|
| Is the platform healthy right now? | Platform health dashboard (§6.1) |
| Which user journey is degraded? | SLO burn alerts (§2) + checkout funnel dashboard |
| Why is this one request slow/failed? | Trace by `traceId` → logs by `traceId` (§4, §3) |
| Did we lose money today? | Money dashboard: settlement diff, failed webhooks, refunds (§6.3) |
| Is search getting worse? | Catalog quality dashboard: zero-result rate, index lag, payload size (§6.4) |
| Is anything silently stuck? | Saga timeout, consumer lag, outbox backlog alerts (§7) |

If a question has no dashboard, alert or query, that is a gap to log in `ISSUES.md`, not a reason to guess.

---

## 2. Service level objectives

Measured per **journey**, not per pod. 30-day rolling window unless stated.

| Journey | SLI | SLO | Error budget |
|---|---|---|---|
| Browse and search | availability of `GET /api/products*` | 99.9%, p95 < 400 ms | 43 min/month |
| Product detail | availability + latency | 99.9%, p95 < 300 ms | 43 min/month |
| Add to cart | success rate | 99.5%, p95 < 500 ms | 3.6 h/month |
| Checkout | successful order creation | 99.5%, p95 < 800 ms | 3.6 h/month |
| Payment callback | settled within 60 s | 99.9% | 43 min/month |
| Seller dashboard | availability | 99.5%, p95 < 1 s | 3.6 h/month |
| Admin overview | availability | 99.0%, p95 < 1.5 s | 7.2 h/month |
| Notification delivery | event → email sent within 5 min | 99.0% | 7.2 h/month |

**Error-budget policy:** at 50% budget burn for a journey, feature work on that service pauses until reliability is restored. This is not advisory — it is recorded in `PROGRESS.md` when triggered.

**Deliberate exclusion:** side-effect lag (email, analytics) never counts against a checkout SLO. Checkout must succeed even when notifications are down.

---

## 3. Logging

- JSON to stdout outside `local`; the platform ships to Loki (or equivalent).
- Mandatory fields: `timestamp`, `level`, `service`, `version`, `traceId`, `spanId`, `userId`, `route`, `status`, `durationMs`, `code`.
- `code` is the stable error code from `ProblemDetail` — this makes error dashboards exact rather than message-grep.
- Levels: `INFO` for state changes and outbound calls; `WARN` for retries and degraded paths; `ERROR` only when a human must act. A `4xx` is never `ERROR`.
- Log at boundaries only: inbound request, outbound call, event publish, event consume, saga step. No logging inside a calculation loop.
- **Redaction at the encoder:** `password|token|authorization|cookie|card|account_number|secret`, plus any value > 4 KB (this catches base64). A redaction unit test is part of every service's suite.
- The platform Logback implementation is `JsonLogEncoder` in `platform-observability`; it emits the required fields on every line and applies redaction to the message, exception message and MDC context. Sensitive MDC keys are replaced wholesale, and key/value secrets embedded in messages are scrubbed before encoding.
- Sampling: 100% of errors, 10% of successful requests, 100% of requests slower than 1 s.

---

## 4. Tracing

- OpenTelemetry; W3C `traceparent` propagated through the gateway, HTTP clients (Feign/WebClient) and broker headers.
- One trace per user request: gateway span → service spans → JDBC spans → outbound call spans → consumer spans joined via the propagated context.
- Span attributes: `order.id`, `store.id`, `payment.provider`, `http.route`, `messaging.destination`. **Never** PII, tokens or amounts tied to a person.
- Sampling: 10% head-based in production; 100% for errors and for traces over 1 s (tail-based at the collector).
- Trace↔log correlation is mandatory: every log line carries `traceId`, and Grafana links logs ↔ traces in both directions.

---

## 5. Metrics

Every service exposes `/actuator/prometheus` with common tags `service`, `version`, `environment`, `instance`. `PlatformMeterRegistryCustomizer` in `platform-observability` applies these tags from the service's deployment configuration.

**Automatic (Micrometer):** `http_server_requests_seconds` histogram (buckets tuned 50 ms … 5 s), JVM heap/GC/threads, Hikari active/idle/pending/acquire time, RabbitMQ consumer lag and publish failures, Resilience4j state and failure rate, outbox backlog.

**Business metrics (required, per owning service):**

| Metric | Type | Owner | Purpose |
|---|---|---|---|
| `orders_created_total{status}` | counter | order | detect a checkout drop before support does |
| `order_value_total{currency}` | counter | order | revenue independent of analytics |
| `stock_reservation_failures_total` | counter | catalog | oversell/contention signal |
| `payment_webhook_total{result}` | counter | payment | gateway health, signature failures |
| `payment_settlement_diff_amount` | gauge | payment | reconciliation drift (pages finance) |
| `payouts_pending_total` | gauge | payout | operational backlog |
| `saga_timeouts_total{saga}` | counter | order | stuck workflows |
| `search_zero_result_rate` | gauge | catalog | catalog quality |
| `catalog_payload_bytes{route}` | summary | catalog | guards the ≤250 KB budget |
| `media_upload_bytes_total` | counter | media | storage growth and abuse |
| `outbox_unpublished_total{service}` | gauge | all producers | relay health |

Cardinality discipline: never put a user id, order id or raw search term on a metric label. Use logs or traces for that.

---

## 6. Dashboards

Each dashboard answers one question, links to its runbook, and is checked at every phase gate for the services that exist.

P0 scaffold (concrete files): Grafana provisioning in `deploy/observability/grafana/` with four dashboards (`platform-health.json`, `checkout-funnel.json`, `money.json`, `catalog-quality.json`). Prometheus rules in `deploy/observability/prometheus/alerts.yml` (each alert carries a `runbook` annotation). Local stack: `docker compose -f deploy/compose/docker-compose.dev.yml --profile observability up -d` (Prometheus :9090, Grafana :3001, Loki :3100, Tempo :3200/OTLP :4318).

P0 runtime evidence (S024, 2026-12-09): Prometheus scrapes `reference-service` at `/actuator/prometheus` (job name kept outside the `khmercraft-*` ServiceDown pattern so an idle reference profile does not page); `High5xxErrorRate` fired under deliberate 500s with `runbook=docs/ops/deploy-rollback.md`; one trace id contained gateway, service and `reference.db.insert` (`db.system=postgresql`) spans in Tempo. Tempo requires explicit OTLP receiver endpoints (`http: 4318`, `grpc: 4317`) and services need `micrometer-registry-prometheus` (BUG-004, BUG-005).

### 6.1 Platform health
Request rate, error rate, p50/p95/p99 per service; saturation (CPU, heap, pool); dependency health; consumer lag; outbox backlog; breaker states.

### 6.2 Checkout funnel
cart created → checkout started → order placed → payment initiated → payment settled → delivered, with drop-off at each step and the dominant error `code` at each drop.

### 6.3 Money
GMV, refunds, payouts pending/paid, settlement diff, failed webhooks, commission accrued, COD exposure. This is the dashboard finance reads; it must be correct rather than pretty.

### 6.4 Catalog quality
Zero-result search rate, top queries, index freshness lag, product page payload size, image 404 rate, archived-product leakage (should be zero).

---

## 7. Alerting

Alert on symptoms, page on user impact, keep the page count small. Every alert has a runbook and an owner; an alert without a runbook is deleted.

| Alert | Condition | Severity | Runbook |
|---|---|---|---|
| Checkout failing | order creation error rate > 2% for 5 min | Page | `checkout.md` |
| Payment webhook stalled | no successful settlement for 10 min in business hours | Page | `payments.md` |
| Settlement mismatch | diff ≠ 0 for one settlement day | Page (finance) | `reconciliation.md` |
| Auth failing | login error rate > 5% for 5 min | Page | `auth.md` |
| Error budget fast burn | 2% of monthly budget in 1 h | Page | per service |
| Catalog latency | p95 > 800 ms for 10 min | Ticket | `catalog.md` |
| Consumer lag | > 10k messages for 10 min | Ticket | `messaging.md` |
| Outbox backlog | unpublished rows > 1,000 or oldest > 5 min | Ticket | `messaging.md` |
| Saga stuck | > 20 orders in a non-terminal pending state older than 30 min | Ticket | `orders.md` |
| DB saturation | connections > 80% or disk > 85% | Ticket | `database.md` |
| Payload regression | 24-item product page > 250 KB | Ticket | `catalog.md` |

Thresholds live in configuration/alert rules, not in this document; this document records the **intent** so an agent can write the rule.

---

## 8. Health probes

| Probe | Checks | Use |
|---|---|---|
| `/actuator/health/liveness` | process alive only | restart decision — must never depend on the DB |
| `/actuator/health/readiness` | DB reachable, migrations applied, broker connection (or documented degraded mode) | traffic decision — fails fast |
| `/actuator/health` | aggregate, for humans | dashboards |

Never point liveness and readiness at the same deep check: a database blip would restart every pod.

---

## 9. Operational verification per phase

A phase cannot exit without recording evidence for each service it delivered:

- [ ] Dashboard section exists and shows real traffic from the phase's smoke test.
- [ ] At least three alerts configured, each with a runbook link.
- [ ] One trace demonstrated end-to-end (gateway → service → DB → event) and pasted into the phase file.
- [ ] One deliberate failure demonstrated (breaker open / degraded response) and its alert fired.
- [ ] Log redaction test green.
- [ ] Metrics names match this document.

---

## 10. Runbooks

The eight runbooks required before production: deploy/rollback, database failover, messaging (DLQ, replay), payments, orders (stuck sagas, stock repair), payouts, security incident (key rotation, token revocation), data repair. Each is short: symptom → dashboards → first three checks → decision tree → escalation.

Index and template: [`../ops/RUNBOOK_INDEX.md`](../ops/RUNBOOK_INDEX.md).

---

## 11. Observability costs

Retention tiers: logs 30 days hot / 90 days cold; traces 7 days; metrics 13 months at reduced resolution. Sampling as in §3–§4. Cardinality budget reviewed monthly. Preview environments are destroyed on merge. Cost per service is tracked — an observability bill that exceeds the infrastructure bill means the sampling or cardinality policy is wrong.

---

*Observability is part of the definition of done (AGENTS.md §6), not a later hardening task.*
