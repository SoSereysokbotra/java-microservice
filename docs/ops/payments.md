# Runbook - Payments and settlement

> **Owner:** Payment owner + SRE · **Severity served:** Page · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboards `money`, `checkout-funnel`; alerts `PaymentWebhookStalled`, `SettlementMismatch`; services payment-service; `EVENT_AND_SAGA_DESIGN.md`

## 1. Symptom
Payment webhook not settling, settlement mismatch, or provider callback errors. Alerts: `PaymentWebhookStalled` (no successful settlement for 10 min in business hours), `SettlementMismatch` (diff != 0).

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel / payment initiation errors | page lead |
| Is money wrong? | settlement diff, ledger query, provider reconciliation | stop affected settlement job; page finance |
| Is data being corrupted? | duplicate settlement/webhook side effects | stop writer/replay; verify idempotency |
| Is it degrading only? | delayed notifications only | ticket |

Blast radius: affected provider, time window, orders/payments.

## 3. First three checks (in order)

1. **Provider/webhook health?** - provider status + webhook receipt logs by `traceId` - expected signed callbacks arriving.
2. **Settlement diff?** - money dashboard / reconciliation query - expected zero diff.
3. **Idempotency?** - `processed_events`/payment settlement unique key (`tran_id`) - expected no duplicate settlement.

## 4. Decision tree

```text
Money mismatch or duplicate settlement?
├─ yes -> stop settlement job/writer, snapshot evidence, escalate finance + data-repair
└─ no  -> webhooks stalled?
          ├─ yes -> check provider + endpoint health; replay only idempotent webhooks
          └─ no  -> escalate with traces/logs
```

## 5. Recovery procedures

- Verify provider signature before any manual replay.
- Replay webhooks only through idempotent handler; never settle twice.
- For mismatch: freeze automated payout/settlement actions for affected window until reconciled.

## 6. Verification after recovery

- Webhook success rate recovers; alert clears.
- Settlement diff returns to zero for affected window.
- No duplicate settlements/refunds.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | payment owner | 10 min / money impact | pager + chat |
| L3 | finance + architecture | confirmed money mismatch | phone |

## 8. Follow-up

- Incident note with provider ids, order/payment ids, diff.
- Add regression test for idempotency/signature path.
