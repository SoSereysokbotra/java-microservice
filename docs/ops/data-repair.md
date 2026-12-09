# Runbook - Data repair

> **Owner:** Data owner · **Severity served:** Page/Ticket · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboards `money`, `platform-health`; alert `SettlementMismatch` (paired); services affected by bad migration/ETL

## 1. Symptom
Bad migration, ETL bug, or manual error corrupted rows. Symptoms include constraint violations, reconciliation mismatch, or incorrect business state.

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout/order errors | page lead |
| Is money wrong? | ledger/settlement diff | stop writers/jobs; page finance |
| Is data being corrupted? | ongoing bad writes | stop writer immediately |
| Is it degrading only? | read-only/reporting impact | ticket |

Blast radius: tables/schemas/ids/time window.

## 3. First three checks (in order)

1. **Is corruption ongoing?** - write error rate, recent deploy/job - expected stopped.
2. **What rows affected?** - bounded SQL query by time window/id range - expected known set.
3. **Is there a safe restore point/snapshot?** - backup/PITR/snapshot metadata - expected available.

## 4. Decision tree

```text
Corruption ongoing?
├─ yes -> stop writer/job, snapshot, then repair
└─ no  -> money/data integrity impacted?
          ├─ yes -> repair with audited SQL/compensating events; no destructive blind fixes
          └─ no  -> forward-fix and add regression test
```

## 5. Recovery procedures

- Take snapshot/backup before mutation.
- Use forward-fix migrations/scripts with idempotent WHERE clauses and row counts.
- Never edit applied Flyway migrations; create a new migration.
- For financial data, prefer compensating ledger entries over deletion.

## 6. Verification after recovery

- Affected rows match expected counts/values.
- Alerts clear; no new corruption.
- Regression test or reconciliation check added.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately when corruption ongoing | pager |
| L2 | data/service owner | diagnosis/repair plan | chat |
| L3 | architecture/finance | money or irreversible risk | phone |

## 8. Follow-up

- Incident note with queries, row counts, evidence.
- Add migration test/guard.
