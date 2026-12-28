# Communication and handover

[README](../README.md) → [docs/index.md](index.md) → **communication.md**

Agent bus, context usage and handover on context loss.

## 1. Agent bus

The agent bus is the shared store for messages between the orchestrator
sessions (workroot and projects) and for the exchange of documents. It is
asynchronous: a message waits until the target session reads it. It connects
projects and workroot without a session having to be started in another one or
a human relaying.

The bus is exposed as the local MCP server `bus` in `opencode.jsonc` with the
tools `bus_register`, `bus_send`, `bus_recv`, `bus_peers`, `bus_put_doc` and
`bus_get_doc`. Messages have a kind (`task`, `message` or `event`) and are
addressed to a project ID or to `*` for a broadcast. A message with the subject
"Ping" is always answered with the subject "Pong" and a short confirmation that
the bus is reachable. A "Pong" is not answered: the round trip ends with the
Pong. The binding rule for the bus stands in
[AGENTS.md, section 4](../AGENTS.md); the orchestrator checks the bus at the
start of each round and before the end of the round with `bus_recv` and
processes new messages.

### Use the bus sparingly

Messages stay short: the receiver reads only subject and core and answers
briefly. Large content does not belong in the message but as a document in the
repository; the message only names the path. Bus documents stored via
`bus_put_doc` lie as runtime state in `.bus/` and are not versioned; durable
content belongs in the repository. Broadcasts reach all sessions and fill all
inboxes, so they are used rarely. The orchestrator may write `.bus/**` as
runtime state per the host permissions; the write authority of the role hook
is unchanged (see
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself)).

### Delivery by the bus watcher

The project ships the local OpenCode plugin
`.opencode/plugins/bus-watcher/`. It watches the own bus inbox and delivers new
messages as a prompt into the session (`delivery: queue`); `/compact` orders
are executed through the session API. The cursor stays with the receiver
(at-least-once), and a marker under `.bus/delivered/` prevents duplicate
delivery. No per-project automation `Bus-Poll` is needed for this setup.

### Message to the human

The human receives questions, decisions and approvals as backlog tasks
assigned to `Mensch` (see
[Task management, section 8](task-management.md#8-rules) and the
[human-question rules][tm-human]).
A chat message may accompany the item but does not replace the task. The task
is closed with the answer recorded in the task or by the human. Keep the
message short and decidable; never put secrets in a message.

### Council

The orchestrator conducts Council votes on the agent bus **fully
autonomously**: it may decide and send a Council vote in answer to a request
from a sibling project without asking the human. The binding rule stands in
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).

- A vote names the questions and the chosen options in one line (for example
  `F2:A F3:A F4:B F7:B`) plus a short reason per choice.
- The orchestrator records the vote it gave in its answer to the human.
- A Council vote is the opinion of this project as a Council member, not a
  binding decision for the asking project; the vote says so.

When the orchestrator faces a question that would otherwise need the human, it
can ask the other bus sessions as Council via `bus_send` with `to: "*"` and
`kind: message`. Delivery uses `inbox/_all/` and the own inbox; the sender
skips its own broadcast. Replies go individually to the asker's inbox with the
subject `Re: Council <question-id>: yes|no|abstain`. Broadcasts fill all
inboxes, so they are used sparingly.

## 2. Context and handover

The orchestrator estimates its context usage. The binding rules are in
[AGENTS.md, section 0](../AGENTS.md#0-the-orchestrator-does-nothing-itself).

### Checkpoint and compact at epic and milestone boundaries

- The orchestrator runs a compact at every epic and every milestone boundary
  to bring the context back down.
- Before the compact it writes a checkpoint: state per task, commits made,
  open findings, next step. `docs/uebergabe.md` is current at that point.
- The compact is triggered at the boundary before the next unit begins — not
  in the middle of a running lane.
- After the compact the orchestrator resumes work from the checkpoint.
- A compact does not replace the handover on context loss.

### Handover on context loss

- The orchestrator does not keep working when it reaches the context limit,
  but writes the handover and stops.
- The handover is the file `docs/uebergabe.md`, not chat text.
- It names the state per task, the next steps, open decisions, known pitfalls
  and the commands that make the state verifiable.
- The orchestrator explicitly tells the human that it is handing over and
  stops working; it does not do "just one more quick" round.

Back-reference: [AGENTS.md](../AGENTS.md).

[tm-human]: task-management.md#questions-decisions-and-approvals-for-the-human
