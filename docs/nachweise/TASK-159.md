# TASK-159 — OpenTelemetry MCP evidence

## Effective configuration in the TASK-159 worktree

The Warden worktree was
`/home/omos/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java/worktrees/M7/task-159-pr`,
at base HEAD `4fc7627d2c70e47166aee46b58484e79cab59100`, with the local
configuration change present.

From that worktree, the following credential-free command exited 0:

```bash
set -o pipefail; /home/omos/opencode/node_modules/.bin/opencode2 debug config | python3 -c 'import json,sys;print(next(x["info"]["mcp"]["servers"]["otel"] for x in json.load(sys.stdin) if x.get("path","").endswith("task-159-pr/opencode.jsonc")))'
```

Sanitized output:

```json
{"type":"local","command":["scripts/run-otel-mcp.sh"],"cwd":"..","protocol":"legacy"}
```

This confirms the `otel` entry in the TASK-159 worktree's effective debug
configuration. The absolute executable path above is the `opencode2` CLI
used for the query; the reported MCP command itself is relative. This result
does not establish that this configuration caused either live connection
below.

## Live MCP status

Workroot ran `/home/omos/opencode/node_modules/.bin/opencode2 mcp list` from
each canonical root. Both commands exited 0; the only relevant sanitized
status was `otel connected`.

| Working directory | HEAD | Exit | Relevant status |
| --- | --- | --- | --- |
| `/home/omos/opencode/opencode-slim-test/Verteilter-Taschenrechner-Java` | `b330dd0d96ec0d59af462f1800063cf95b454121` | 0 | `otel connected` |
| `/home/omos/opencode/opencode-slim-test/_tpl_Project` | `26ca4d1f5de7526c4c5afa026e6b8ac8a2b2830b` | 0 | `otel connected` |

## Limits

The effective configuration source for these live entries has not been
established. The Java root at the recorded HEAD has no local `otel` entry;
the parent workroot `.opencode/opencode.json` is a possible source, not a
verified one. `_tpl_Project` has its own candidate configuration using
`../scripts/run-otel-mcp.sh`, no `cwd`, and the legacy protocol, but its
causal role in the reported connection is also unproven.

The debug-config query proves configuration resolution for the TASK-159
worktree only. A live OpenCode launch from a feature-worktree root has not
been demonstrated. No absolute path to the underlying `otel-mcp` executable
is inferred from the relative command.
