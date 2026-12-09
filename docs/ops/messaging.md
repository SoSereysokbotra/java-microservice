# Runbook - Messaging: DLQ, replay, outbox backlog

> **Owner:** Platform · **Severity served:** Ticket/Page · **Last exercised:** not yet · **Status:** DRAFT
> **Related:** dashboards `platform-health`; alerts `ConsumerLag`, `OutboxBacklog`; services all event producers/consumers; `EVENT_AND_SAGA_DESIGN.md`

## 1. Symptom
Consumer lag grows, DLQ messages appear, or outbox rows remain unpublished. Alerts: `ConsumerLag` (>10k messages for 10 min), `OutboxBacklog` (unpublished >1000 or oldest >5 min).

## 2. Impact - decide this first

| Question | How to answer | Action if yes |
|---|---|---|
| Are customers unable to buy? | checkout funnel | page lead; messaging lag alone must not break checkout (degrade side effects) |
| Is money wrong? | money dashboard / settlement diff | stop replay until idempotency confirmed; page finance |
| Is data being corrupted? | duplicate side effects, constraint errors | stop consumer/replay |
| Is it degrading only? | side effects delayed (email/search/analytics) | ticket |

Blast radius: identify affected event type, producer service, consumer group.

## 3. First three checks (in order)

1. **Outbox backlog?** - `select count(*), min(created_at) from outbox_event where published_at is null;` (service schema) - expected near 0.
2. **Broker/consumer health?** - RabbitMQ management / queue depth / consumer count - expected consumers connected, no unbounded growth.
3. **DLQ cause?** - inspect DLQ message headers/error and consumer logs by `traceId` - expected identifiable poison or transient failure.

## 4. Decision tree

```text
Outbox unpublished growing?
├─ yes -> relay/broker down: fix relay/broker, do NOT republish manually before confirming ids
└─ no  -> DLQ growing?
          ├─ yes -> poison message? fix consumer, then replay after idempotency check
          └─ no  -> consumer lag only: scale consumer / check downstream dependency
```

## 5. Recovery procedures

```sql
-- Inspect unpublished outbox rows (run in the owning service schema)
SELECT id, type, created_at, published_at FROM outbox_event WHERE published_at IS NULL ORDER BY created_at LIMIT 50;
```

Replay DLQ only after confirming consumer is idempotent on `event_id` and the fix is deployed. Move messages back to the source queue in small batches; verify no duplicate business effect.

## 6. Verification after recovery

- Outbox backlog returns to 0 / oldest under 1 min.
- Consumer lag drains; DLQ stops growing.
- No duplicate side effects (processed_events / business state check).

## 7. Escalation

| Level | Who | When | How |
|---|---|---|---|
| L1 | on-call engineer | immediately for money-impacting events | pager |
| L2 | platform/service owner | 15 min no diagnosis | chat |
| L3 | architecture | data integrity / replay uncertainty | phone |

## 8. Follow-up

- Record event ids, cause, replay count.
- Add/adjust idempotency test and alert threshold.
