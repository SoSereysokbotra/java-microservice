# Runbook - Orders: stuck sagas, stock repair

> **Owner:** Order owner · **Severity served:** Page/Ticket · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboards `checkout-funnel`, `platform-health`; alerts `CheckoutFailing`, `SagaStuck`; services order-service, catalog-service

## 1. Symptom
Checkout failures or orders stuck in non-terminal pending states. Alerts: `CheckoutFailing` (order creation error rate >2% for 5 min), `SagaStuck` (>20 orders in a non-terminal pending state older than 30 min).

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel / order creation errors | page lead |
| Is money wrong? | payment/refund state vs order state | involve payments runbook |
| Is data being corrupted? | duplicate orders/stock reservations | stop writer/retry |
| Is it degrading only? | delayed side effects | ticket |

Blast radius: affected order ids, stores, time window.

## 3. First three checks (in order)

1. **Checkout error cause?** - logs/traces by `traceId`, dominant error `code` - expected actionable code (validation/stock/payment dependency).
2. **Stuck saga state?** - query orders/saga rows older than threshold in non-terminal state - expected bounded count.
3. **Stock reservation mismatch?** - compare reservations vs order state - expected no orphan reservations.

## 4. Decision tree

```text
Checkout failing now?
├─ yes -> recent deploy? rollback (deploy-rollback.md) else dependency down?
└─ no  -> saga stuck?
          ├─ yes -> identify stuck step; repair idempotently (release/reserve/confirm) after evidence
          └─ no  -> escalate
```

## 5. Recovery procedures

- Use idempotent repair commands/jobs only; never manually double-release stock.
- If stock repair needed, reconcile reservation key (`orderId`) before applying change.
- Snapshot affected rows before mutation.

## 6. Verification after recovery

- Checkout error rate returns to baseline; alert clears.
- Stuck orders drain or reach known terminal/manual-review state.
- No oversell/double stock release.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | order owner | 15 min no diagnosis | chat |
| L3 | architecture | money/stock integrity risk | phone |

## 8. Follow-up

- Incident note with order ids and saga step.
- Add regression/idempotency test.
