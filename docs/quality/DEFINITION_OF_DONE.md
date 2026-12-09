# Definition of Done

> **Status:** NORMATIVE · **Owner:** Engineering Lead · **Last reviewed:** P0 planning
> **Rule:** "done" is a checklist with evidence, not an opinion. Anything not ticked is either still in progress or explicitly logged as debt.

---

## 1. Five levels

| Level | Unit | Used when |
|---|---|---|
| L1 | A change (commit) | every commit |
| L2 | An endpoint | implementing any §20 route |
| L3 | A service | closing that service's build within a phase |
| L4 | A phase | closing `PHASE-P<n>.md` |
| L5 | A feature (1–81) | verifying §9 coverage |

---

## 2. L1 — A change is done when

- [ ] Compiles on Java 21; Enforcer passes.
- [ ] Unit + slice tests for the touched module pass.
- [ ] Behaviour matches §19/§20 exactly (status, code, shape), or the deviation is documented.
- [ ] ArchUnit rules still pass (layering, no `@Transactional` outside `service/`).
- [ ] No banned practice introduced ([`../../ENGINEERING_STANDARDS.md`](../../ENGINEERING_STANDARDS.md) §3.1).
- [ ] No secret, token, hash, PII or base64 in logs or responses.
- [ ] Docs affected by the change are updated in the same commit.
- [ ] Commit contains one logical rollback unit; implementation, tests, and required docs for that outcome stay together, while unrelated outcomes are split.
- [ ] Commit message follows `<phase>/<service>: <imperative summary> (<BR, endpoint, or task id>)`.
- [ ] Work is on a short-lived topic branch from current `main`, squash-merged into `main` (directly or via PR) after local verification passes; the CI run on the resulting `main` commit is green (ADR-0022).

---

## 3. L2 — An endpoint is done when

- [ ] Exists at its legacy path **and** its `/api/v1` alias.
- [ ] Request validation matches §19.5 (fields, ranges, unknown-field policy).
- [ ] Success status and body match §19.6 field for field.
- [ ] Every documented error returns its `code` and status.
- [ ] Ownership check returns `404` (tested), role check returns `403` (tested).
- [ ] Idempotency implemented if the mutation can retry.
- [ ] Events (if any) go through the outbox in the same transaction.
- [ ] Tests: success, validation, ownership, plus a domain-specific case.
- [ ] OpenAPI exported and committed; no unexplained contract diff.
- [ ] Query count does not grow with page size (list endpoints).
- [ ] Response size inside the budget (list endpoints).
- [ ] Log lines carry `traceId` and a stable `code` on failure.

---

## 4. L3 — A service is done when

- [ ] Owns its schema; Flyway migrations apply from empty and are never edited retroactively.
- [ ] No cross-schema query; no shared entity; no cross-service foreign key.
- [ ] Every endpoint for that service in §20 (and the phase) exists and is contract-tested.
- [ ] Every BR that names the service has a test.
- [ ] Every published event is in the outbox; every consumed event is idempotent.
- [ ] DLQ configured where it consumes; replay procedure documented.
- [ ] Health probes (liveness ≠ readiness), metrics, and at least three alerts with runbook links.
- [ ] JSON logs with redaction, proven by a test.
- [ ] Docker image builds, runs non-root, has an SBOM and a signature.
- [ ] Secrets come from the secret manager; missing security-critical config fails startup.
- [ ] Performance smoke meets the SLO for its journeys.
- [ ] `docker compose up` + `./mvnw -q verify` green from a clean checkout.
- [ ] Service section of `SERVICE_CATALOG.md` and `DATA_MODEL.md` matches reality.

---

## 5. L4 — A phase is done when

- [ ] Every task in `PHASE-P<n>.md` is checked, or explicitly reported as deferred with a `TECH_DEBT.md` entry.
- [ ] Every in-scope §22.2 acceptance id is green **and listed individually** in the report.
- [ ] The phase exit gate is satisfied with evidence pasted into the file.
- [ ] OpenAPI diff clean or differences justified line by line.
- [ ] Contract/golden fixtures updated.
- [ ] Migrations listed; none edited after application.
- [ ] Events published/consumed listed.
- [ ] Docs updated per the `AGENTS.md` §8 matrix.
- [ ] `TODO(decision)` count reviewed; each has a Q-id.
- [ ] `PROGRESS.md` updated (status, %, verification command + real result).
- [ ] `HANDOFF.md` rewritten; `SESSION_LOG.md` appended.
- [ ] Completion report uses the `AGENTS.md` §9 format, including anything not done.

**A phase with an unexplained contract difference, a skipped test or a silently dropped task is not done.**

---

## 6. L5 — A feature (from §9) is done when

- [ ] Behaviour matches the §9 row and the legacy UI, verified in staging.
- [ ] Positive, negative and boundary cases covered by automated tests.
- [ ] Permission matrix verified: guest, buyer, seller, admin — with the exact status codes.
- [ ] Role/ownership enforcement proven (`403` for role, `404` for tenancy).
- [ ] Khmer and English content present where user-facing (feature 81 considerations).
- [ ] No base64, no N+1, no unbounded list, no client-trusted money.
- [ ] Row is marked complete in [`../agent/TRACEABILITY.md`](../agent/TRACEABILITY.md).
- [ ] Product-owner sign-off recorded (or explicitly pending with a Q-id).

All 81 features must satisfy L5 before the project is declared complete.

---

## 7. What "done" is not

| Claim | Why it is not done |
|---|---|
| "Code is written" | untested code is unverified behaviour |
| "Tests pass locally" | not evidence until CI is green |
| "Works on my machine" | requires `docker compose up` + `verify` from a clean checkout |
| "Only the docs are missing" | docs are part of the change (A-22) |
| "I'll add tests in the next session" | the phase gate fails; log debt and say so |
| "The contract diff is probably fine" | differences must be absent or justified |
| "Everything works" | unsupported by evidence; state what was verified and how |

---

## 8. Evidence format

For every completion claim, record:

```text
Command:  ./mvnw -q -pl services/order-service -am test
Result:   BUILD SUCCESS — 214 tests, 0 failures, 0 skipped (47.2s)
Evidence: CI run #1234 / phase-file section 6
```

Unverifiable claims are treated as not done.

---

*This document is referenced by `AGENTS.md` §6 and every phase file. Changing it requires an ADR and a note in the phase that adopts the change.*
