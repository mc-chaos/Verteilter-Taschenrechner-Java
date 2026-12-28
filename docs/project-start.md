# Project start

[README](../README.md) → [docs/index.md](index.md) → **project-start.md**

What applies from the start signal. Pre-project rules: [workflow.md](workflow.md).
Back-reference: [AGENTS.md](../AGENTS.md)

## 1. Start signal

Project start is reached when:

- `backlog init` has been run,
- milestone `M1` is defined,
- the task obligation is active,
- the clarification questions are answered.

### Clarification before the start signal

**Principle:** The orchestrator makes no assumptions about tools, versions,
version managers, frameworks, package managers, test strategy, interfaces or
target environment. If it cannot substantiate a decision from the project
description, it asks. Many clarifying questions are welcome, not annoying.

**Missing tools:** If a tool is missing, the orchestrator reports it and asks.
It does not install it, does not replace it and assumes no version.

**Question catalogue:** Before the start the orchestrator clarifies:

- runtime and version,
- version manager (`nvm`, `volta`, `fnm`, `asdf`, `uv`, `rustup`) and whether
  it is present,
- package manager,
- test framework and test types,
- web UI and frontend stack,
- database and migrations,
- interfaces and protocols,
- deployment, containers and target environment,
- naming and language conventions, including two mandatory questions:
  - **language of the project documentation:** everything written in the
    project (docs, README, CHANGELOG, backlog tasks, code comments where
    required). The default of this project is English; another choice is
    possible and justified.
  - **language of the chat interface:** the language in which the agent
    answers the human. The default is German unless the human switches;
    another choice is possible and justified.
- language servers (LSP): which languages and servers the project needs,
  whether they are present and how they are procured project-locally (see
  [docs/lsp.md](lsp.md); no global installations),
- MCP integrations: which MCP servers and tools development uses, how they
  are configured (project configuration such as `opencode.jsonc` or the agent
  configuration) and which permissions they receive,
- installed skills and their review status: every skill needs an entry in the
  skill review register (`docs/skills-review.md`) with the hash from
  `skills-lock.json`; a skill without an entry is not used,
- acceptance criteria and definition of done.

**Process:** Questions are asked in summarized blocks, not individually. The
human's answer is binding. Answers are recorded at the existing places: in
the technology table of [docs/PROJECT.md](PROJECT.md), as assumptions in
section 8 of [docs/SPECS.md](SPECS.md) and, for decisions with alternatives,
as an ADR under `docs/adr/`. Versions belong in the project's dependency
file (`engines` in `package.json`, `.nvmrc`), not in
[docs/tools.md](tools.md), which deliberately stays version-free.

**Blockade:** An open question blocks the start. Deciding "provisionally" is
not permitted. Only an explicit instruction by the human to decide itself is
an exception; the decision is then recorded with justification as an ADR.

**Self-test:** If the orchestrator cannot point to the place in the project
description that answers a question, it asks.

**Suspicion:** A project start without a single clarifying question is
suspicious unless the description is provably complete.

Details: [section 8](principles.md#8-no-assumptions-about-the-target) and
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).

Until then the pre-project rules apply: branch and worktree according to
`{{branch-name}}`, no milestone, no task ID.

## 2. Milestones

Milestones use `M<number>` and optionally `M<number>.<number>` (for example
`M1` and `M1.1`). Their status values are `planned`, `active`, `completed`
and `cancelled`.

Each milestone is created in the backlog and led in the milestone table of
[docs/PROJECT.md](PROJECT.md). That table is maintained by another lane and is
not duplicated here. From project start every branch and worktree belongs to
exactly one task and follows the
[branch pattern](workflow.md#1-branch-naming-convention).

A milestone is completed when all assigned tasks are complete, gate evidence
linked, its metrics captured and a retro conducted. Completed and cancelled
milestones remain with their status in the table; their tasks move into the
backlog archive.

### M1: Walking Skeleton

- Thin end-to-end slice through all planned components.
- Locally startable, with at least one end-to-end acceptance test.
- Only afterwards build breadth and depth.
- A milestone M1 without a runnable slice is not a stage but a collection of
  parts.

## 3. Spikes

- Timeboxed, insight goal instead of delivery goal.
- Result: decision plus short report.
- Spike code is not merged; it is discarded or rewritten.
- A spike without an answer to the initial question is a lost task.

## 4. Decisions and spec delta

Every decision with alternatives is recorded: context, options, chosen
option, justification, consequences, date, author. Filing: ADR under
`docs/adr/` per the [binding ADR template](adr/README.md).

If a decision changes the specification, a delta belongs to it:

- before (word-for-word),
- after (complete),
- reason,
- impact on contracts and tests.

A silent rewording is drift and a finding.

## 5. Gates

Order: **Test → Judge → Devil → Review → Merge.**

Before the gate chain stands **Spec before code**: the specification (or the
spec delta) exists before the first line of code and is named in the task;
implementation without a specification is a process finding and is not
checked ([workflow.md](workflow.md) section 9).

- **Test — Validator agent:** checks formatter, linter and tests and delivers
  commands, exit codes and logs. Does not check whether acceptance criteria
  are fulfilled.
- **Judge — skill `judge` (`.agents/skills/judge/`):** checks whether all
  acceptance criteria are fulfilled and all evidence is present. Does not
  check code quality. The skill is created by another lane.
- **Devil:** before implementation the agent `skeptic` (if installed on the
  host) tries to break the proposal deliberately; for finished changes that is
  taken over by the security agent `paladin`. If `skeptic` is unavailable,
  the orchestrator takes the opposing position and notes that in the vote.
- **Review — `paladin` plus review method from
  [docs/templates/review.md](templates/review.md):** checks security and
  review findings. Possible votes: `pass`, `fail`, `fail-with-conditions`.
- **Merge — Orchestrator:** merges only when all gates are green.

Every reviewing agent writes its vote **itself into the backlog task**:

```bash
backlog task edit <task-id> \
  --comment "Test: pass. Eleven checks exit 0, 105 tests. Evidence:
docs/nachweise/<task-id>.md" \
  --comment-author validator
```

The orchestrator transcribes no vote. It checks with
`backlog task view <task-id>` whether all four votes are present and routes.
Long evidence lies as a file under `docs/nachweise/<task-id>.md` and is linked
from the task.

- `fail` without a nameable defect is invalid.
- **The orchestrator does not build and does not check.** It has no write
  right; see [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).
  A finding goes back to the lane that wrote the file.
- At most three runs per task and gate, then `Blocked`.
- The same error in two tasks: mandatory retro.

### Return contract for reviewing agents

A reviewing agent writes its vote into the backlog task and answers the
orchestrator with **at most 150 words**:

- the verdict,
- one line per open condition with `File:line`,
- the path of the evidence file if it created one.

The justification belongs in the task comment, not in the answer. A report of
1500 words costs the orchestrator context without enabling a decision. The
orchestrator does not read it.

An agent that does not observe this limit is a finding against the
assignment, not against the changed code.

### Wave gates

With parallel lanes of the same wave, a common gate chain instead of one
chain per task may run when all involved tasks share the same base, the same
toolchain and disjoint write areas.

The orchestrator must justify that in the task comment. Without justification
the chain per task applies.

### Observing the order of the gates

The gates run **sequentially**, not in parallel. Judge checks whether the
acceptance criteria are fulfilled **and the evidence is present**. If Judge
starts before the test gate has filed its vote, it does not find the evidence
and must give `fail` — although the matter is substantively in order. That is
a process error, not a defect of the change.

Binding order:

1. **Test** run and vote filed.
2. **Judge** run with the test vote as input.
3. **Devil** and **Review** run.
4. **Merge** only when all four votes are present and green.

Devil and Review may run in parallel to steps 1 and 2 because they check the
code and not the test evidence. Judge may not.

### Reviewers without write authority

A reading reviewer cannot create a file. But it can call the `backlog` CLI —
that is a normal tool and not a write access to a file that would be denied to
it.

Binding procedure:

- The reviewer writes its vote itself with
  `backlog task edit <task-id> --comment ... --comment-author <agent>`.
- Transcription by the orchestrator is **impermissible**. It inflates the
  orchestrator's context and violates
  [AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).
- If a reviewer really has no CLI tool, it is not deployed as reviewer;
  instead a writing agent applies the review method. The judge skill is the
  model for this.
- The orchestrator never accepts a vote as text.

### Format rules for votes

A vote is a versioned Markdown file and subject to the same checks as any
other file. For `.editorconfig` `indent_size = 2` applies; the
`EDITORCONFIG_EDITORCONFIG_CHECKER` rejects every line whose leading spaces
are not a multiple of two. Continuation lines under a numbered list are
therefore indented with **four** spaces, not three or five.

`scripts/normalize-markdown.sh` corrects this before commit:

```bash
scripts/normalize-markdown.sh docs/nachweise/
```

Votes stand in the backlog task and are produced by the CLI; they are not
subject to this check.

The script changes only indentation, never content.

Foundations for the gates: [Testing](testing.md) and
[Observability](observability.md).

## 6. Task completion and evidence

The binding general definition of done stands in
[AGENTS.md, section 6](../AGENTS.md#6-definition-of-done). This section
describes the task-related gate evidence and does not replace or duplicate it.

For the task gate evidence before the merge:

1. Acceptance criteria fulfilled and proven.
2. Red test documented that fails without the change.
3. Formatter, linter, tests green.
4. Review `pass`, no open veto, no open security finding "high".
5. Documentation updated in the same task.
6. No new `TODO` comments without a task.

After the merge:

1. The platform default subject of the merge commit stays unchanged; task ID
   and milestone need not stand there and are proven in the task and pull
   request.
2. Verification on the merge result is green.
3. Evidence linked in the task.

## 7. Metrics

Per milestone: cycle time per task (median), rework share, gate failure rate,
blocked time, tokens per start (bytes / 4), red incidents.

Without numbers the retro is a conversation, not an improvement.

## 8. Start probe

```bash
scripts/doctor.sh
```

Checks hook installation (including `core.hooksPath` and symlink target),
executability of the hook scripts. `skills-lock.json` is validated with
`jq`, falling back to `python3`; without both tools there is a warning. A
missing `backlog/` is also reported as a warning. Exit 1 occurs only on real
errors.
