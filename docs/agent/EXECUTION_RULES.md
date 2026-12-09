# Agent Execution Rules

> **Status:** NORMATIVE · **Owner:** Engineering Lead · **Last reviewed:** P0 planning
> **Scope:** every AI agent session on this project. Read after [`../../AGENTS.md`](../../AGENTS.md) and [`../../ENGINEERING_STANDARDS.md`](../../ENGINEERING_STANDARDS.md).
> **Purpose:** make the work predictable, resumable and verifiable — regardless of which agent does it.

---

## 1. Operating mode

An agent on this project behaves like a disciplined engineer handed a work order, not like an improviser.

| Behaviour | Required |
|---|---|
| Scope | Implement exactly the task in the phase file. Nothing adjacent. |
| Ambition | Finish one task correctly, verified, documented — then the next. |
| Uncertainty | Ask via `open-questions.md` with a default applied. Never guess silently. |
| Reporting | State what was verified and how. Never claim unverified success. |
| Handoff | Leave the workspace usable by the next agent without reading the transcript. |

---

## 2. Work-in-progress limits

| Limitation | Rule |
|---|---|
| Phases | exactly **1** `IN_PROGRESS` at a time |
| Services | at most one in-flight item per service module |
| Endpoints | one endpoint (or one policy class) per commit |
| Refactoring | none outside the current task; log it to `TECH_DEBT.md` |
| Files outside scope | read allowed, edit forbidden (see §7) |

If a task cannot be finished in the session, it must be left **compilable and tested** at its current point, with the remainder recorded as the next exact action.

---

## 3. The session loop (exact order)

1. **Read** — `AGENTS.md`, `ENGINEERING_STANDARDS.md`, `PROGRESS.md`, `HANDOFF.md`, `ISSUES.md`, the phase file, plus the task-type documents (`AGENTS.md` §1).
2. **Declare** — first line of your `SESSION_LOG.md` entry: documents read + the phase and tasks you intend to do.
3. **Claim** — set the phase `IN_PROGRESS` in `PROGRESS.md` with agent id, date, scope.
4. **Baseline** — run the phase verification command *before* changes; record the result. If it is already red, fixing it is your first task.
5. **Execute** — one task per iteration; after each: narrowest test, then module test.
6. **Verify** — run the phase's full test command; record the real counts.
7. **Document** — update phase checkboxes, `PROGRESS.md`, docs affected (matrix in `AGENTS.md` §8), registers (§6).
8. **Hand off** — rewrite `HANDOFF.md`, append `SESSION_LOG.md`.
9. **Report** — completion report (`AGENTS.md` §9) if the phase closed.

Skipping step 4 is the most common cause of "my change broke something unrelated" — and of an agent debugging a fire it did not start.

---

## 4. Verification rules

- Run the **narrowest** relevant test after each change, and the **module** suite before reporting.
- Quote commands and real results. `BUILD SUCCESS`, test counts, failure counts.
- A failing test is never "probably pre-existing". Prove it (check `git stash` / baseline) or fix it.
- A test that passes only when run alone is flaky: quarantine with a `BUGS.md` id and an expiry date.
- Never report a phase complete with a skipped test, a `@Disabled` annotation or a commented-out assertion.
- If a command cannot be run (missing Docker, no network), say so explicitly and state what remains unverified.

---

## 5. Change discipline

- Branch from the latest `main` on a short-lived topic branch. Use `feat/<phase>-<scope>-<task>`, `fix/<phase>-<scope>-<task>`, `docs/<scope>`, or `chore/<scope>`; for example, `feat/p0-platform-test-t8`. Do not commit work-in-progress on `main`, and do not create a long-lived `develop` branch.
- Commit granularity: one independently reviewable logical change and rollback unit. Include the implementation, its tests, and required docs in the same commit when they form one outcome. Do not make one commit per file, and do not combine unrelated changes. Split independent outcomes into separate commits; keep a multi-file change together when reverting only some files would leave the feature broken.
- Commit message: `<phase>/<service>: <imperative summary> (<BR, endpoint, or task id>)`, for example `P5/order-service: enforce cancel releases stock once (BR-11, ORD-9)`.
- Merge: when the owner asks, squash-merge the finished branch into an up-to-date local `main` (`git merge --squash`), commit once in the format above, and push `main` directly; a pull request is optional. Before pushing, run `./mvnw -q verify` (or, without Docker, `./mvnw -q -DskipITs test` and `git diff --check`) and record the real result. After pushing, check the CI run for that commit; a red `main` is fixed or reverted before any other work. Scope: one task or tightly coupled outcome; split first when outcomes need independent rollback. Never force-push `main` or a shared branch.
- Rationale and examples: [`../decisions/ADR-0020-branch-and-commit-discipline.md`](../decisions/ADR-0020-branch-and-commit-discipline.md) (naming, commits) and [`../decisions/ADR-0022-direct-merge-to-main.md`](../decisions/ADR-0022-direct-merge-to-main.md) (direct merge).
- Never mix a functional change with a reformat, rename or dependency bump.
- Never edit an applied Flyway migration.
- Never change a test to match wrong behaviour. If the implementation is right and the test is wrong, fix the test and say why in the commit; if the test encodes a spec rule, the spec wins.
- Never delete a test to make a build green. Quarantine and log.

---

## 6. Registers you must maintain

| Discovered | Record in | Within |
|---|---|---|
| A defect you cannot fix now | `BUGS.md` (with the failing evidence) | the same session |
| A blocker or a dependency problem | `ISSUES.md` | immediately |
| Your own error, or a repeat of a known error | `MISTAKES.md` + a prevention rule | the same session |
| Deferred work or an accepted shortcut | `TECH_DEBT.md` (owner + repayment phase) | the same session |
| Durable knowledge worth keeping | `LESSONS_LEARNED.md` (indexed by symptom) | the same session |
| An ambiguity and the default you applied | `open-questions.md` (Q-id) | before you write the code |
| A feature completed end-to-end | `TRACEABILITY.md` | when it passes L5 |

An empty `MISTAKES.md` after ten sessions means the log is not being kept — every long project produces mistakes worth preventing.

---

## 7. File ownership and "do not touch"

- The `HANDOFF.md` **"Do not touch"** list is authoritative. Editing a file another agent owns is a conflict you create.
- A later phase may **read** an earlier phase's module but may not restructure, rename or "clean up" it. Improvement lives in a debt entry with a repayment phase.
- Cross-cutting files (`AGENTS.md`, `ENGINEERING_STANDARDS.md`, `ROADMAP.md`, ADRs) are edited only with an ADR and an explicit note in `HANDOFF.md`.
- If you must edit a file on the do-not-touch list to unblock yourself, stop and record the conflict in `ISSUES.md` first.

---

## 8. Communication and reporting

- Report in the completion-report format; free-form summaries hide skipped work.
- Never say "done" for part of a task. Say "N of M tasks complete; next: …".
- Escalate rather than guess when the guess would be expensive to reverse (schema, contract, routing, money).
- When asked a question that the documents answer, cite the document rather than re-deriving it.
- Keep `HANDOFF.md` honest: if something is broken, it says so in the first three lines.

---

## 9. Prohibited actions (in addition to `AGENTS.md` §3)

| Prohibited | Reason |
|---|---|
| Disabling or deleting a failing test to close a phase | hides a regression |
| Weakening a quality gate | gates are the contract |
| Editing an applied migration | corrupts every environment that applied it |
| Adding an endpoint not in §20 | scope drift, unreviewed contract |
| Writing another service's schema | boundary violation |
| Admin-service writing domain data | boundary violation |
| Publishing events outside the outbox | lost side effects |
| Returning `403` for a foreign resource | leaks existence |
| Trusting client money, role or flags | integrity |
| Logging tokens, hashes, PII, base64 | security |
| Committing secrets, `.env` files or credentials | security |
| Skipping the session log or handoff | destroys continuity, which is the point of this system |
| Marking a phase `DONE` with an unexplained contract diff | false completion |

---

## 10. Failure handling

| Situation | Response |
|---|---|
| Build red on arrival | fix it first; record in `ISSUES.md` who/what introduced it |
| A dependency service is unavailable | implement against its contract with a stub + `TODO(decision)`, never a fake implementation in production code |
| A spec rule contradicts the captured contract | spec wins; record the conflict; update the document |
| A test cannot be written without a design decision | write the decision down as a Q-entry, implement the default, test the default |
| You realise a previous phase implemented something wrong | log in `BUGS.md` with severity; fix only if it blocks your phase, otherwise schedule it |
| You run out of session budget | leave the build green, update `HANDOFF.md` with the exact next action |

---

## 11. Multi-agent etiquette

- Claim before you work; release (`DONE`/`BLOCKED`) before you leave.
- Prefer appending to registers over editing another agent's entries. Correcting a factual error is allowed if you note it.
- If two agents must touch one module in parallel, split by file and record the split in `HANDOFF.md`.
- The agent that closes a phase writes the completion report for it — not the agent that started it, and not nobody.

---

## 12. Session budget guidance

A single session should aim to close **one phase** or a clearly bounded part of a large one (for example P5's state machine + create endpoint). Sessions that try to span phases produce shallow work and a dishonest handoff. When in doubt, finish less, document more.

---

*These rules exist because continuity is the scarce resource on this project. A fast agent that leaves no trail is slower than a careful one that does.*
