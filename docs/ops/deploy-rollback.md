# Runbook - Deploy and rollback

> **Owner:** SRE · **Severity served:** Page/Ticket · **Last exercised:** 2026-12-09 (P0 G0 drill) · **Status:** ACTIVE
> **Related:** dashboards `platform-health`, alerts `DeployGoneWrong`, `CatalogLatencyOrPayloadRegression`; services all; ADR-0020

## 1. Symptom
A deploy causes errors/latency regression, or an operator needs to revert a bad release. Paging alert: `DeployGoneWrong` (error rate/health regression after deploy) or ticket `CatalogLatencyOrPayloadRegression`.

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel dashboard | page on-call lead, roll back |
| Is money wrong? | money dashboard / settlement diff | stop affected job; page finance; see `payments.md` |
| Is data being corrupted? | write errors, constraint violations, outbox DLQ | stop writer before restoring; see `data-repair.md` |
| Is it degrading only? | latency/error trend, no data/money impact | ticket, roll back if SLO burn accelerates |

Blast radius: name the service/version/environment affected; confirm whether gateway routing changed.

## 3. First three checks (in order)

1. **What changed?** - `git log --oneline -5` / deployment record / image tag - expected: known release. Deviation: unknown image = stop and escalate.
2. **Is the new version unhealthy?** - Grafana `platform-health` (error rate, p95, readiness) / `GET /actuator/health/readiness` - expected: green within 5 min. Deviation: rollback.
3. **Is rollback safe?** - check migration expand/contract state (`flyway_schema_history`) and whether new writes depend on new columns - expected: backward-compatible migration. If destructive migration already applied, use forward-fix/data-repair, not binary rollback.

## 4. Decision tree

```text
Is the newest deploy within the last 60 minutes?
├─ yes -> roll back (section 5) and re-check in 5 minutes
└─ no  -> Is a dependency hard-down (DB, broker, provider)?
          ├─ yes -> follow dependency runbook, keep service up if it degrades safely
          └─ no  -> is it data-related?
                    ├─ yes -> stop writer, snapshot, then data repair
                    └─ no  -> escalate with evidence collected above
```

## 5. Recovery procedures

```bash
# Docker/compose (local/staging reference) - one command, previous image tag
docker tag khmercraft/reference-service:local khmercraft/reference-service:previous          # keep the known-good image
REFERENCE_IMAGE_TAG=previous docker compose -f deploy/compose/docker-compose.dev.yml \
  --profile reference up -d --no-deps --force-recreate reference-service

# Kubernetes (production shape)
kubectl rollout undo deployment/<service> -n khmercraft
kubectl rollout status deployment/<service> -n khmercraft
```

Expected: previous ReplicaSet becomes ready; readiness passes; error rate returns to baseline.
Rollback of rollback: `kubectl rollout undo` again or redeploy known-good image tag.

## 6. Verification after recovery

- Alert clears.
- SLO error rate/latency returns to baseline within 10 minutes.
- No duplicate side effects (check outbox published rows / consumer dedupe).
- Record deployed image tag and incident note.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | service owner | 15 min without diagnosis | pager + chat |
| L3 | architecture/security | money/data integrity involved | phone |

## 8. Follow-up

- Write incident note (timeline, root cause, impact, actions).
- New failure mode becomes alert/test/BUG entry, not memory.
- Update this runbook in the same change as the fix.
