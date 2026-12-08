# ADR-0018 — Phase Plan Reconciliation

> **Status:** Accepted · **Date:** P0 planning · **Deciders:** Architecture, Engineering Lead
> **Affects:** [`../roadmap/ROADMAP.md`](../roadmap/ROADMAP.md), all phase files, `AGENTS.md` §3 (A-4)

---

## Context

The specification contains two plans that do not align:

- **§10 (Migration roadmap)** defines six phases: `0 Foundation`, `1 Edge and identity`, `2 Catalog read path`, `3 Commerce write path`, `4 Seller and admin`, `5 Decommission`, with calendar durations for a team of 5–7 and exit criteria phrased for a human team.
- **§22.1 (Build phases)** defines fourteen phases `P0 … P13` with explicit deliverables, dependency edges and acceptance-test references, and §23.1 rule 3 says "implement in the order of §22".

Both are normative-ish: §10 is narrative guidance, §22 sits inside the normative part. An agent told "phase 2" by one document and "phase 2" by the other would build different things — §10's phase 2 is catalog+store+media, §22's P2 is catalog read only. This ambiguity is dangerous precisely because phase boundaries gate testing.

## Decision

1. **§22.1 `P0 … P13` is the authoritative phase decomposition.** It is finer, it is normative, and it is the only one with per-phase acceptance tests.
2. **§10's six phases are re-cast as "milestones"** — reporting groupings that map onto P-numbers, used for stakeholder communication and for the gate definitions `G0 … G6` of spec §17.3:

| Milestone (§10) | P-numbers | Gate |
|---|---|---|
| M0 Foundation | P0 | G0 Platform ready |
| M1 Edge and identity | P1 (+ notification templates) | G1 Identity ready |
| M2 Catalog read path | P2, P3 (+ P7 for media) | G2 Read parity |
| M3 Commerce write path | P4, P5, P6 | G3 Money safe |
| M4 Seller and admin | P7, P8, P9, P10, P11 | G4 Seller complete, G5 Admin complete |
| M5 Hardening and cutover | P12, P13 | G6 Decommission-ready |

3. **Phase identifiers in all project documents are `P0 … P13`.** Milestones are never used as work units, only as reporting labels.
4. **Gate evidence** (G0–G6) is recorded in the phase file that closes the milestone, so there is exactly one place to look.
5. **Calendar estimates from §10.2/§16** are retained as planning guidance, not commitments, and are not used to gate anything.

## Known count mismatches inside §22 (recorded, not silently resolved)

Three ranges in §22.1 do not match the §22.2 catalog. In each case **§22.2 wins**, because it enumerates the individual tests while §22.1 summarises them:

| §22.1 says | §22.2 defines | Applied | Question |
|---|---|---|---|
| P12 exit: `ADMIN-1…ADMIN-8` | `ADMIN-1…ADMIN-7` | seven ids | Q-23 |
| P10 exit: `PROMO-1…PROMO-8` | `PROMO-1…PROMO-11` (discounts included) | eleven ids | Q-24 |
| Not in §22.1 | `SEC-2` says 61 req/min on login; §8.6 says 5/15 min | §8.6 numbers, `SEC-2` asserts the documented limit | Q-25 |

## Consequences

**Positive.** One unambiguous build order, matching the normative spec, with a test set per phase. Stakeholders keep the six-phase story they were told, without it competing with execution.

**Negative.** The roadmap and the phase files are more granular than §10; a reader of both must consult this ADR to understand the mapping. Mitigated by the mapping table appearing in `ROADMAP.md` §2 and here.

**Neutral.** Effort totals from §16 are reused per phase but re-attributed; they remain estimates.

## Compliance

- `ROADMAP.md` §2 carries the P↔M mapping; the phase files use only P-numbers.
- `PROGRESS.md` tracks P-numbers and, per milestone, whether its gate is satisfied.
- An agent must never say "phase 2" without a `P` prefix.

---

*Superseding this ADR requires re-cutting the phase files, which is a re-plan — not a refactor.*
