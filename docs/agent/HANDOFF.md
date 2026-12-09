# Handoff

> **Status:** LIVE — rewritten 2026-12-09 (S026). P0 DONE / G0 MET. P1 in progress: T1–T3 complete.

## 1. Phase state

| Field | Value |
|---|---|
| Current phase | `P1 — Edge and identity (auth-service)` |
| Phase status | `IN_PROGRESS` (15%; P0 is `DONE` with G0 `MET`) |
| Last completed task | P1-T3 — buyer registration: §19.5 validation, normalisation, `409 EMAIL_IN_USE`, hashed code issue, `user.registered.v1`/`email.requested.v1` outbox, verified green (S026) |
| Next exact action | P1-T4: verification. Add `EmailVerificationCodeRepository` lookup by user + unexpired code, `AuthVerificationService.verifyEmail(...)` for `POST /auth/verify-email` (§20.1 body `{email,code}`, `400 INVALID_CODE`), mark `User.markEmailVerified()`, bump attempts (max 5), append `user.verified.v1`, and start the session for AUTH-1. Re-read §19.6 auth-success shape and BR-54 first. |

## 2. Verification status

| Command | Actual result |
|---|---|
| `./mvnw -q -pl services/auth-service -am verify` | exit 0; surefire `AuthConfigurationTest` 1, `UserTest` 4; failsafe `AuthSchemaIT` 4, `RegistrationIT` 7 — 16 tests, 0 failures/errors/skips; JaCoCo gate passed |
| `git diff --check` | exit 0 before the S026 edits |
| Full `./mvnw -q verify` | NOT RUN in S026 — only auth-service changed; last full run was green at 169 tests (S024) |
| Docker | Compose stack healthy; ITs use Testcontainers (Postgres 17.12, RabbitMQ 4, Redis 7.4) |

## 3. Files touched

| Path | Purpose |
|---|---|
| `services/auth-service/src/main/java/dev/khmercraft/auth/api/RegisterRequest.java` | §19.5 validation for the register body; strict unknown-field rejection |
| `.../api/NormalizedEmailDeserializer.java` | BR-50 trim + lower-case before validation |
| `.../api/RegistrationController.java` | `POST /auth/register` on `/auth`, `/api/auth`, `/api/v1/auth`; `201 {message,email}` |
| `.../api/AuthExceptionHandler.java` | Platform dual-envelope advice; validation/JSON errors → `422 VALIDATION_ERROR` |
| `.../service/RegistrationService.java` | Transaction: user + code + both outbox events; duplicate → `409 EMAIL_IN_USE` |
| `.../domain/VerificationCodes.java` | BR-54 code generation, SHA-256 hash, 10-minute TTL |
| `.../domain/EmailVerificationCode.java`, `.../repo/EmailVerificationCodeRepository.java` | persisted hashed code |
| `.../domain/User.java` | phone-aware `newAccount` overload (no other behaviour added) |
| `services/auth-service/src/main/resources/application.yml` | `spring.jackson.deserialization.fail-on-unknown-properties: true` |
| `services/auth-service/src/test/java/dev/khmercraft/auth/RegistrationIT.java` | 7 registration ITs (AUTH-1/AUTH-2, validation, normalisation, prefix) |
| `docs/phases/PHASE-P1.md`, `docs/agent/PROGRESS.md`, `docs/agent/HANDOFF.md`, `docs/agent/SESSION_LOG.md` | T3 evidence and S026 registers |
| `docs/decisions/open-questions.md` | Q-38 (registration locale), Q-39 (async email vs 503) |

## 4. Open decisions

| ID | Default applied |
|---|---|
| Q-38 | New registrations publish `locale: "en"`; `users` has no locale column until T12. |
| Q-39 | Registration always appends `email.requested.v1` and returns `201`; `503 EMAIL_NOT_CONFIGURED` is deferred to T17 because delivery is asynchronous. |
| Q-26 | `register-seller` store half stays deferred to P3. |

## 5. Known broken / partial

- P1-T4…T20 are not implemented. There is **no login, refresh, JWT, JWKS, logout, reset, profile, address, wishlist, admin, OAuth, rate-limit, notification or token-bridge code** yet.
- Registration issues the code and appends `email.requested.v1`, but **no consumer exists until P1-T17**, so no mail is sent in the running stack; the code is only visible in the DB/outbox.
- OpenAPI export for auth is deferred to P1-T20 (the `contracts/openapi` directory is still empty by design).
- Nothing is failing: all tests currently present are green.

## 6. Do not touch

| Path / scope | Reason |
|---|---|
| `spring-boot-microservices-migration.md`, `AGENTS.md`, `ENGINEERING_STANDARDS.md` | normative |
| `deploy/ci/trivy-waivers.txt` | only ADR-0021 CVE ids |
| `docs/phases/PHASE-P2.md` onward, `services/*` other than `auth-service` | later phases |
| `main` / remote | only merge or push when the owner asks (ADR-0022) |

## 7. Environment notes

| Item | Value |
|---|---|
| Workspace | `D:\Java + Microservice` |
| Branch | `feat/p0-t17-g0-evidence`; commits `e0d0f14` (P0 G0 evidence), `7471013` (P1-T1/T2) and the S026 P1-T3 commit |
| Base | `main` at `8a4a9d6` locally; last merged main commit `cb38a99` CI 48239920479 green |
| Java | JDK 24 at `C:\Program Files\Java\jdk-24` (`JAVA_HOME`); project release 21 |
| Maven | `./mvnw` under bash (Git Bash) |
| Docker | Running; local compose stack healthy; test ITs use Testcontainers |
| Git remote | origin https://github.com/SoSereysokbotra/java-microservice.git |
