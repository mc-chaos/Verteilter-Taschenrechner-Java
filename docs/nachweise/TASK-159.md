# TASK-159 — OpenTelemetry MCP evidence

This record separates the PR #162 configuration, machine diagnostics for
the canonical and candidate Java roots, and the user's report about both
Java roots.

## PR #162 configuration

The Java root `opencode.jsonc` declares the local server as:

```json
{"type":"local","command":["scripts/run-otel-mcp.sh"],"cwd":"..","protocol":"legacy"}
```

This is the configuration declaration in the project file. By itself, it
does not show that this file supplied the settings for a particular live
connection.

## Prior TASK-159 worktree debug-config check

In the Warden worktree
`/home/omos/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M7/task-159-pr`,
at base HEAD `4fc7627d2c70e47166aee46b58484e79cab59100`, the following
credential-free command exited 0:

```bash
set -o pipefail; opencode2 debug config | python3 -c 'import json,sys;print(next(x["info"]["mcp"]["servers"]["otel"] for x in json.load(sys.stdin) if x.get("path","").endswith("task-159-pr/opencode.jsonc")))'
```

Sanitized output:

```json
{"type":"local","command":["scripts/run-otel-mcp.sh"],"cwd":"..","protocol":"legacy"}
```

This confirms the `otel` entry in that TASK-159 worktree's effective debug
configuration only. It does not identify the configuration source for the
canonical-root GET or establish configuration resolution in the candidate
worktree for PR #162.

## Canonical Java-root runtime check

A signed, read-only GET for the canonical Java root was verified. Its
sanitized result was:

| Requested root | HTTP status | Response location | MCP status |
| --- | --- | --- | --- |
| Canonical Java project root | 200 | Matched the requested root | `otel=connected` |

The request was read-only. Endpoint address and credential material are not
included here.

The returned evidence did not preserve the signed-GET client command or its
shell exit code; HTTP 200 is the response status, not a known shell exit.

## Candidate-worktree diagnostic

For candidate worktree
`/home/omos/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M7/task-159-otel-config-pr`
at HEAD `54f9d857ec91d04020bacad96176a6da57b7f4d6`, the signed, read-only
GET to `/api/mcp` used `location[directory]` set to that URL-encoded
worktree path. It returned HTTP 200 and a matching
`location.directory`; the `otel` status was `null`/not determined. This
value does not establish that the MCP was disconnected or connected.

The returned evidence did not preserve the exact signed-GET client command
or its shell exit code; HTTP 200 is the response status, not a known shell
exit.

An in-memory JSON filter over `opencode debug config` exited 0 and reported
the following; its exact filter expression was not preserved:

- candidate document discovered: `true`,
- native candidate `mcp.servers.otel` entry present: `false`,
- candidate `cwd == ".."`: `false`,
- higher-priority same-name entries with a `disabled` value: `[]`.

No raw configuration, command strings or secrets are recorded. The candidate
`opencode.jsonc` static declaration, read earlier, contains
`mcp.servers.otel` with `cwd: ".."` and `protocol: "legacy"`. This conflicts
with the in-memory filter result; the discrepancy is unresolved and is not
explained here by an assumed configuration source or precedence rule. The
candidate diagnostic therefore failed to establish its effective `otel`
configuration or a connected runtime status.

## User report

The user reports that both Java roots use `cwd: ".."` and start the MCP
cleanly. This is distinct from the machine evidence: the canonical-root GET
reported `otel=connected`, while the candidate GET returned `otel` as
`null`/not determined and the config filter did not establish an effective
entry.
