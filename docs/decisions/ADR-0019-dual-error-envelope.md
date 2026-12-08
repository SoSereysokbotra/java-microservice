# ADR-0019 — Dual Error-Envelope Implementation

> **Status:** Accepted · **Date:** P0 planning · **Deciders:** Architecture, Engineering Lead
> **Affects:** `platform-common`, every service's error handling, [`../architecture/API_CONTRACT_STRATEGY.md`](../architecture/API_CONTRACT_STRATEGY.md) §3

---

## Context

Two error contracts must coexist:

- The Angular client's interceptor reads `error.code`, then `error.message`, from `{ "error": { "code", "message", "details" } }` (spec §4.5, §19.6, D13).
- `/api/v1` should speak RFC 9457 `ProblemDetail` for new clients, carrying the same stable `code`.

The specification says "implement a `GlobalExceptionHandler` with a compatibility mode selected by path or `Accept` header" (§4.5) and separately says legacy paths keep the envelope while `/api/v1` returns `ProblemDetail` (§9 feature 77, §11.6). It does not say how to select the mode deterministically, nor how to avoid two divergent error taxonomies drifting apart — which is the real risk: a code that means one thing on legacy paths and another on `/api/v1` makes the observability key worthless.

## Decision

1. **Selection is by request path, never by `Accept` sniffing alone.** `/api/v1/**` → `ProblemDetail`; everything else → legacy envelope. A client cannot accidentally change its error shape by setting a header.
2. **One taxonomy, one exception type.** Domain code throws typed exceptions carrying a `code` from a single `ErrorCode` enum in `platform-common`. The renderer decides the *shape*; the *code* is identical on both surfaces.
3. **One handler base class** (`PlatformExceptionHandler` in `platform-common`) with the mapping table (exception → status + code). Services extend it only to add service-specific mappings; they never build error bodies by hand.
4. **Status/code mapping is exhaustive and tested.** A parameterised test asserts every `ErrorCode` renders the documented status in both modes. A new code without a mapping fails the test.
5. **Validation errors are field-scoped in both modes**: legacy `details: { field: message }`, v1 `errors: [{ field, message }]`.
6. **`details`/`errors` are omitted when empty** — never `null`, never `{}` (legacy clients test for absence).
7. **No leakage in either mode:** no stack traces, SQL, class names, service names or internal ids. A `500` is `INTERNAL_ERROR` with a request id the user can quote.
8. **Compatibility is proven, not asserted:** golden-response fixture tests for a representative set of failures (validation, conflict, not-owned, unauthorized, rate-limited) run against both path families.

## Consequences

**Positive.** Deterministic behaviour, one code taxonomy, and error dashboards keyed on `code` work across both surfaces. The dual contract is testable and cannot silently drift. Adding `/api/v1` later for a legacy endpoint requires no error-related work.

**Negative.** Two renderers and two fixture sets to maintain while legacy exists. Every service must extend the base handler rather than roll its own — enforced by an ArchUnit rule ("no `@RestControllerAdvice` may construct error bodies directly").

**Neutral.** When legacy paths are retired (ADR-0003 sunset), the legacy renderer is deleted with them and this ADR is superseded.

## Compliance

- `platform-common` owns the renderer, the `ErrorCode` enum and the mapping test.
- `ENGINEERING_STANDARDS.md` §5.3 is the operational statement.
- A new error code requires: enum entry, mapping, both-mode fixture, and a phase-file note.

---

*This ADR resolves an implementation ambiguity in spec §4.5/§9-77; it does not change the client-facing contract.*
