# Phase P1 — Edge and Identity (`auth-service`)

> **Status:** IN_PROGRESS (claimed 2026-12-09, S025) · **Milestone:** M1 · **Gate:** G1 · **Depends on:** P0 · **Effort:** ~18 person-weeks
> **Spec:** §5.1, §8, §19.2, §19.3 (BR-50…BR-56), §19.5, §19.6, §20.1, §20.16, §21.7, §22.1 (P1), §22.2 (AUTH)
> **Services:** `auth-service`, `notification-service` (email templates only)

---

## 1. Objective

Every other service depends on identity. When P1 closes, **every existing user can log in through the new stack**, tokens are valid at the gateway, and the legacy application still accepts them (token bridge). Nothing else may proceed until this is true.

---

## 2. Scope

### 2.1 Endpoints (§20.1, §20.16, §20.13 subset)

| Method | Path | Notes |
|---|---|---|
| POST | `/auth/register` | `201 {message,email}`, **no session** |
| POST | `/auth/register-seller` | creates user + store draft, starts a session, returns store |
| POST | `/auth/login` | `expectedRole` optional; role mismatch → `401 INVALID_CREDENTIALS` |
| POST | `/auth/refresh` | rotates; reuse revokes the family |
| POST | `/auth/logout` | revokes family, clears cookies, denylists `jti` |
| POST | `/auth/verify-email` | starts the session |
| POST | `/auth/resend-code` | always `200` |
| POST | `/auth/forgot-password` | always `200` |
| POST | `/auth/reset-password` | single-use token |
| PATCH | `/auth/change-password` | bumps `token_version`, keeps current session |
| GET | `/auth/me` | safe projection |
| GET | `/auth/google`, `/auth/google/callback` | signed, expiring `state`; safe `returnUrl` |
| GET | `/auth/telegram`, `/auth/telegram/callback` | OIDC/JWKS verification |
| PATCH | `/api/auth/me` | profile: name, phone, locale, avatar |
| GET/POST/PATCH/DELETE | `/api/addresses` | address book, max 20, one default |
| GET/POST/DELETE | `/api/wishlist` | idempotent, ≤200 merge |
| GET | `/api/admin/users` | search/pagination |
| PATCH | `/api/admin/users/{id}/status` | suspend/reactivate; bumps `token_version` |

Every path also exists under `/api/v1/auth/**` etc. (C-1).

### 2.2 Business rules
BR-50 (email/password policy), BR-51 (lockout 5/15), BR-52 (token lifetimes), BR-53 (`token_version`), BR-54 (verification code), BR-55 (reset token), BR-56 (404 for foreign resources).

### 2.3 Schema
`users`, `refresh_tokens`, `password_reset_tokens`, `email_verification_codes`, `oauth_accounts`, `user_addresses`, `wishlist_items` (§6.2) + `outbox_events` (§21.2).

### 2.4 Events
**Publish:** `user.registered.v1`, `user.verified.v1`, `user.password.changed.v1`, `user.suspended.v1`, `user.profile.updated.v1`.
**Consume:** none required.
**Emit (via notification):** `email.requested.v1` for `verify-email`, `password-reset`.

### 2.5 Cross-service calls

`store-service` does not exist until P3, and auth-service may never write store data (A-5, AR-1). The split is fixed by **Q-26**:

- `POST /auth/register-seller` creates the `SELLER` user, starts the session, and emits `user.registered.v1` **with a seller intent** in the same transaction (outbox).
- The response carries the store intent and the issued tokens; it does **not** claim a persisted store.
- `store-service` consumes `user.registered.v1` from P3 and creates the draft store (`onboardingStatus=COMPLETED`, `verificationStatus=UNVERIFIED`, `subscriptionPlan=STARTER`).
- `AUTH-12`'s role/session assertions are proven in P1; its **store-row assertion is re-run in P3** and recorded in the P3 completion report. G1 must state this split explicitly rather than tick a test it cannot observe.

Do not stub a fake cross-service call, and do not create a local `stores` table to make the test pass.

---

## 3. Tasks

| ID | Task |
|---|---|
| [x] P1-T1 | Flyway migrations for all 7 auth tables + outbox |
| [x] P1-T2 | `User` entity, `UserRole`/`UserStatus` enums (§19.2), BCrypt(12) encoder |
| [x] P1-T3 | Registration (buyer): validation per §19.5, normalisation, unique constraint → `409 EMAIL_IN_USE`, code issue, `user.registered.v1` |
| P1-T4 | Email verification: hashed 6-digit code, 10 min, 5 attempts, session start |
| P1-T5 | Login: lockout counters, constant-time compare, `expectedRole`, cookies + body token alias |
| P1-T6 | Refresh rotation with reuse detection revoking the family |
| P1-T7 | Logout: family revoke + `jti` denylist (Redis) |
| P1-T8 | Forgot/reset password: hashed single-use token, `token_version` bump, revoke sessions |
| P1-T9 | Change password: current-password check, reuse-of-last-3 rejection, other sessions revoked |
| P1-T10 | `JwtService`: RS256 sign/verify, claims, pinned algorithm, `ver` check, JWKS endpoint |
| P1-T11 | `SecurityFilterChain` per spec §8.2 + legacy-shaped `AuthenticationEntryPoint` |
| P1-T12 | `/auth/me`, `PATCH /api/auth/me`, address book CRUD + default handling |
| P1-T13 | Wishlist CRUD + idempotent merge |
| P1-T14 | Admin user list + status change with audit hook (`admin_audit_log` lands in P12; write the event now) |
| P1-T15 | OAuth Google (authorization code, signed state) and Telegram (OIDC/JWKS cache 1 h) |
| P1-T16 | Redis rate limits: login (IP+email), register (IP), reset/resend (IP+email) |
| P1-T17 | `notification-service` minimal: `email.requested.v1` consumer, Thymeleaf, `verify-email` + `password-reset` templates, `email_logs` |
| P1-T18 | Token bridge: legacy stack validates the new RS256 public key; documented + tested |
| P1-T19 | Seed users (spec §22.3) dev-profile gated, idempotent |
| P1-T20 | OpenAPI export + contract fixtures for every auth response shape |

**Evidence (S026):** T3 — `POST /auth/register` (also `/api/auth` and `/api/v1/auth`) validates per §19.5 (`RegisterRequest`), trims/lower-cases the email before validation, trims name/phone, rejects unknown fields (`spring.jackson.deserialization.fail-on-unknown-properties`), maps the duplicate (pre-check and `ux_users_email` flush race) to `409 EMAIL_IN_USE`, inserts the BUYER with BCrypt(12), issues a SHA-256-hashed 6-digit code valid 10 minutes (BR-54), and appends `user.registered.v1` plus `email.requested.v1` in the same transaction. Returns `201 {message,email}` with no session (AUTH-1). Covered by `RegistrationIT` (7 tests: success + code/events, duplicate case-insensitivity, normalisation, weak password, confirmation mismatch, unknown field, legacy prefix).

**Evidence (S025):** T1 — `services/auth-service/src/main/resources/db/migration/V2__auth_schema.sql` materialises §6.2 auth DDL verbatim (`users`, `refresh_tokens`, `password_reset_tokens`, `email_verification_codes`, `oauth_accounts`, `user_addresses`, `wishlist_items`) on top of the platform `V1` outbox/idempotency/processed-events migration; `spring.flyway.locations` = `classpath:db/platform,classpath:db/migration`. T2 — `domain/User`, `UserRole`, `UserStatus` (§19.2 values `BUYER/SELLER/ADMIN`, `ACTIVE/SUSPENDED`), `AuthConfiguration` provides BCrypt cost 12 and the UUIDv7 `IdGenerator`. Covered by `AuthSchemaIT` (4 tests), `UserTest` (4), `AuthConfigurationTest` (1).

---

## 4. Dependencies and prerequisites

P0 gate complete (outbox, error renderer, security base, CI). Redis and Postgres running. Mailpit available for email tests.

---

## 5. Testing requirements

**Acceptance IDs (§22.2):** `AUTH-1 … AUTH-12` — all green. Highlights:
- AUTH-1 registration starts no session; verification does.
- AUTH-4 lockout: 5 failures then `423` even with the correct password.
- AUTH-6 role mismatch is `401`, not a disclosure.
- AUTH-7/AUTH-8 rotation and reuse-detection family revocation.
- AUTH-9 `401 TOKEN_STALE` after a password change.
- AUTH-10 attempt-limited codes; AUTH-11 no enumeration; AUTH-12 seller registration shape.

**Additional mandatory tests:** ownership `404` on addresses and wishlist; validation matrix per §19.5 (name, email, password, phone, confirmPassword); unknown-field rejection; token tests (expired, wrong `iss`, wrong `aud`, `alg:none`, tampered payload, denied `jti`); redaction test on auth logs; OAuth state tampering; rate-limit burst → `429`.

---

## 6. Exit gate (G1)

- [ ] `AUTH-1 … AUTH-12` green, **with AUTH-12's store-row assertion deferred to P3 by Q-26** and the deferral written into this phase's completion report (the role and session halves are green here).
- [ ] Scripted login replay for 100% of migrated users (anonymised hashes) succeeds.
- [ ] Token bridge proven: a token minted by `auth-service` is accepted by the legacy app.
- [ ] Cookies carry the contract names and correct attributes per environment.
- [ ] Lockout, rate limits and reuse detection demonstrated, not just unit-tested.
- [ ] `notification-service` sends verification and reset email; `email_logs` rows exist.
- [ ] No secret, hash, token or code value appears in logs (redaction test).
- [ ] OpenAPI committed; `/api/v1` aliases present; legacy shapes byte-identical to §19.6.
- [ ] Login p95 ≤ legacy baseline (measured).
- [ ] Completion report appended; `PROGRESS.md` and `HANDOFF.md` updated.

---

## 7. Risks and watch items

| Risk | Watch for | Response |
|---|---|---|
| Lockout counters in memory | restart resets an attacker's budget | counters in the database |
| Timing leak on unknown email | measurable response-time difference | constant-time compare + dummy hash |
| Cookie attribute mismatch | `Secure` on localhost breaking dev | profile-specific attributes, documented |
| OAuth `state` not verified | account takeover via callback forgery | signed, expiring state; test tampering |
| Seller registration faking store creation | a stub service call appearing | outbox intent + Q-entry until P3 |
| Token bridge forgotten | legacy rejects new tokens at P2 | it is a G1 gate item |

---

## 8. Documentation to update

`SECURITY_ARCHITECTURE.md` (any deviation), `API_CONTRACT_STRATEGY.md` (contracts + quirks), `DATA_MODEL.md` (final columns), `open-questions.md` (Q-13 wishlist merge, Q-02 frontend), phase result in `PROGRESS.md`.

---

## 9. Completion report

Append the §9 template from `AGENTS.md` with: endpoints count, BRs BR-50…BR-56, tests, `AUTH-1…AUTH-12` green, migrations list, events published, deviations, contract diff, verification command and result.
