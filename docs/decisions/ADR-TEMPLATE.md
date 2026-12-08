# ADR Template

> Copy this file to `ADR-00NN-<short-title>.md`, fill every section, add a row to [`ADR-INDEX.md`](ADR-INDEX.md), and link it from every document it affects.

---

# ADR-00NN — <Title>

> **Status:** Proposed | Accepted | Superseded by ADR-00MM | Deprecated · **Date:** YYYY-MM-DD
> **Deciders:** <roles> · **Supersedes:** <ADR or nothing> · **Superseded by:** <ADR or —>
> **Affects:** <documents, modules, services, phases>

## Context

What forces a decision now? State the facts, the constraints and the conflicting sources. If the specification already decides it, say where (§ and decision id) — this ADR then records implementation detail, not a new choice. Never reopen a locked decision (`ADR-0001…0016`) without amending spec §19.1 in the same change.

## Options considered

| Option | Pros | Cons | Chosen? |
|---|---|---|---|
| A | | | |
| B | | | |
| C | | | |

## Decision

One paragraph, imperative, unambiguous. An agent must be able to implement it without asking a follow-up question. If the decision has rules, number them.

## Consequences

- **Positive:** what becomes easier, safer or cheaper.
- **Negative:** what becomes harder, and what we accept as a cost.
- **Neutral:** what changes without being better or worse.
- **Reversibility:** how hard it is to undo, and what it would cost.

## Compliance

How is this enforced? Name the test, the ArchUnit rule, the CI gate, the review checklist item, or the lint rule. An ADR with no enforcement mechanism is an aspiration.

## Notes

Links to the documents this ADR changed. If it changed `ENGINEERING_STANDARDS.md`, list the section.

---

## Guidance

- One decision per ADR. If the title needs "and", split it.
- Write for the agent who joins in six months and has only the code and this file.
- Accepted ADRs are immutable: correct by superseding, never by editing the decision.
- Keep it short. Two pages is a long ADR; six is a design document and belongs in `docs/architecture/`.
