# Runbook - Payouts

> **Owner:** Payout owner · **Severity served:** Page/Ticket · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboard `money`; alert `DoublePayoutOrLedgerImbalance`; services payout-service, payment-service

## 1. Symptom
Seller paid twice, not paid, or payout ledger imbalance. Alert: `DoublePayoutOrLedgerImbalance`.

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel | not usually; keep buying up unless shared dependency |
| Is money wrong? | payout ledger / provider transfer records | stop payout job immediately; page finance |
| Is data being corrupted? | duplicate payout rows/transfers | stop writer/replay |
| Is it degrading only? | delayed payout only | ticket |

Blast radius: seller ids, payout ids, transfer ids, time window.

## 3. First three checks (in order)

1. **Duplicate transfer?** - provider transfer ids vs payout ledger - expected one transfer per payout id.
2. **Ledger balance?** - sum debits/credits for affected payout - expected balanced.
3. **Job/retry cause?** - worker logs/traces, idempotency keys - expected no duplicate effect.

## 4. Decision tree

```text
Money moved incorrectly?
├─ yes -> stop payout worker, freeze affected sellers/payouts, escalate finance
└─ no  -> payout delayed? inspect outbox/consumer/job lag
```

## 5. Recovery procedures

- Disable payout job before any manual correction.
- Use ledger correction entries; never delete financial rows.
- Reconcile provider transfer state before retry.

## 6. Verification after recovery

- No new duplicate transfers.
- Ledger balanced for affected window.
- Alert clears.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | payout owner + finance | money impact | pager + chat |
| L3 | architecture/security | suspected fraud/tampering | phone |

## 8. Follow-up

- Incident note with payout/transfer ids.
- Add idempotency/regression test.
