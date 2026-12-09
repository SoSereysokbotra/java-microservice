# Runbook - Security incident

> **Owner:** Security · **Severity served:** Page · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboards `platform-health`; alerts `AuthFailing`, `SuspectedKeyOrTokenCompromise`; services auth-service, api-gateway

## 1. Symptom
Authentication failures spike, suspicious token/key usage, or credential/key compromise suspected. Alerts: `AuthFailing` (login error rate >5% for 5 min), `SuspectedKeyOrTokenCompromise`.

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy/login? | auth/login error rate | page lead |
| Is money wrong? | fraud/payment anomalies | involve payments/finance |
| Is data being corrupted/exposed? | audit logs, suspicious access | contain first |
| Is it degrading only? | isolated failures | ticket |

Blast radius: affected users, tokens, keys, services, time window.

## 3. First three checks (in order)

1. **Auth/service health?** - auth-service/gateway errors, readiness - expected healthy.
2. **Compromise indicator?** - audit logs, abnormal token use, leaked secret signal - expected none.
3. **Scope?** - affected key/token/user population and entry point.

## 4. Decision tree

```text
Confirmed/suspected compromise?
├─ yes -> revoke/rotate in order: compromised credential -> refresh tokens/sessions -> signing keys -> redeploy
└─ no  -> auth regression/dependency down? rollback or dependency runbook
```

## 5. Recovery procedures

- Rotate secrets/keys using secret manager; never commit secrets.
- Revoke affected tokens/sessions; force re-auth where required.
- Preserve audit evidence before cleanup.

## 6. Verification after recovery

- Auth success rate recovers; alert clears.
- Revoked tokens fail; new tokens work.
- No unauthorized access continues in audit logs.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | security owner | suspected compromise | pager + chat |
| L3 | architecture/legal/comms as needed | confirmed breach/data exposure | phone |

## 8. Follow-up

- Incident note with timeline and affected scope (no secrets).
- Rotate remaining at-risk credentials; add detection/test.
