# Runbook Template

> Copy to `<topic>.md` in this directory, add it to [`RUNBOOK_INDEX.md`](RUNBOOK_INDEX.md) §1 and §2, and assign an owner before the alert that needs it is enabled.

---

# Runbook — <Topic>

> **Owner:** <role> · **Severity served:** Page / Ticket · **Last exercised:** YYYY-MM-DD by <person> · **Status:** DRAFT / EXERCISED
> **Related:** dashboards, alerts, services, ADRs

## 1. Symptom

What the alert says, in the words of the pager. One paragraph. If two alerts can fire for the same underlying failure, say so and point at the canonical one.

## 2. Impact — decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel dashboard | page the on-call lead |
| Is money wrong? | settlement diff, ledger query | stop the affected job; page finance |
| Is data being corrupted? | write error rate, constraint violations | stop the writer before restoring |
| Is it degrading only? | latency/error trend | ticket, no page |

State the blast radius explicitly: which journeys, which stores, which regions.

## 3. First three checks (in order)

1. **<Check>** — command or dashboard panel — expected value — what a deviation means.
2. **<Check>** — …
3. **<Check>** — …

Never more than three before a decision. If a fourth check is needed, that is part of the decision tree.

## 4. Decision tree

```text
Is the newest deploy within the last 60 minutes?
├── yes → roll back (section 5) and re-check in 5 minutes
└── no  → Is a dependency hard-down (DB, broker, provider)?
          ├── yes → follow the dependency's runbook, keep the service up if it degrades safely
          └── no  → is it data-related?
                    ├── yes → stop the writer, snapshot, then data repair
                    └── no  → escalate with the evidence collected above
```

## 5. Recovery procedures

For each action: the exact command, the expected output, the rollback of the action itself, and the verification that it worked. Commands are copy-pasteable and idempotent where possible.

```bash
# example
kubectl rollout undo deployment/<service> -n <namespace>
```

## 6. Verification after recovery

- The alert clears.
- The SLO error rate returns to baseline within N minutes.
- No duplicate side effects (events published once, no double payout).
- A post-incident check proves the state, not just the symptoms.

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately | pager |
| L2 | service owner | 15 min without a diagnosis | pager + chat |
| L3 | architecture / security | money or data integrity involved | phone |

## 8. Follow-up

- Incident note: what happened, the timeline, the root cause, the customer impact, the follow-up actions with owners.
- Any new failure mode discovered becomes an alert, a test, or a `BUGS.md` entry — not just a memory.
- Update this runbook in the same change as the fix.

---

*A runbook that has never been exercised is a hypothesis. Mark it exercised only after someone who did not write it followed it successfully.*
