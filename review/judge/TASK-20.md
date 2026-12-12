# Vote: judge — TASK-20

- **Task ID:** `TASK-20`
- **Gate:** `judge`
- **Reviewer (role or agent):** judge
- **Date:** `2026-12-11`
- **Verdict:** `pass`

## Findings

Re-checked state: worktree `worktrees/m1-task-20-skeleton`, branch
`M1/task-20-walking-skeleton`, HEAD `608825c` (trace propagation
`b189a6f`, proof `608825c`); `backlog task view TASK-20 --plain` with
acceptance criteria #1–#3. This replaces the first vote
(`fail-mit-Auflagen`, condition A1). Own re-run:
`./mvnw clean verify` → `BUILD SUCCESS` (contract, backend, frontend);
`podman compose config` → exit 0. No new `TODO` comments without a task
(`grep -rn TODO backend/src frontend/src services/webui tests/e2e
docs/nachweise/TASK-20.md` → no hits). Earlier gate condition (test gate)
was already closed and remains closed after `b189a6f`.

- **#1 E2E test computes 6 times 7 and sees 42 in the display: met.**
  `tests/e2e/calculator.robot:12-17`; Robot run 4/4 passed
  (`tmp/validator/robot.log:6,14-18`); history entries `6*7=42`
  (`tmp/validator/api-history.json:1`). The versioned proof records the
  same flow (`docs/nachweise/TASK-20.md:18-22`).
- **#2 Result is stored in H2 and in Artemis: met.**
  `CalculationEndpoint.java:100-110` still saves and publishes
  (`calculationRepository.save` :106, `replyPublisher.publishResult`
  :107); `CalculationRepository.java:16-22` inserts into H2;
  `ReplyPublisher.java:38-41` sends to the reply queue with
  `setJMSCorrelationID`; consumed reply `{"status":"done","result":"3"}`
  (`tmp/validator/api-result-1.json:1`) and the H2-backed history read
  (`HistoryRepository.java:18-26`) close the loop. Post-fix stack check
  recorded in the task handover: POST → 202, poll →
  `{"status":"done","result":"42"}`, history entry present.
- **#3 One trace contains frontend and backend spans with correlation
  ID: met — condition A1 closed.** Versioned proof
  `docs/nachweise/TASK-20.md:24-33`: one calculation, correlation id
  `ee0c7fac-b02b-4666-bb32-c785d10687f6`; frontend span `cef291899f56372b`
  and backend span `3deaf58d5770295a` share trace id
  `df64d7382ec692b056e0b51beb7e6783`, correlation id as attribute on
  both spans. Mechanism in code: backend extracts the W3C `traceparent`
  SOAP header (`CalculationEndpoint.java:44,117-137`), makes it current
  and starts the `calculate` span as its child (:89-90), tagging the
  correlation id (:92,153-158).
- **Known deviation (not a defect):** nginx injects a 32-hex span id
  instead of the W3C 16-hex form (`services/webui/nginx.conf:25-29,43`;
  `docs/nachweise/TASK-20.md:37`). `docs/SPECS.md` FR-26/NFR-20 require
  no specific format, so this does not block #3.
- **Documentation in the same task:** proof file
  `docs/nachweise/TASK-20.md` (committed, `608825c`),
  `tests/README.md:38-40`, deviation documented in
  `services/webui/nginx.conf:25-29`.

Checked completeness and consistency only, not style or architecture.

## Conditions

- [ ] none — A1 from the first verdict is closed by
  `docs/nachweise/TASK-20.md:24-33` plus
  `CalculationEndpoint.java:89-90,117-137`.
