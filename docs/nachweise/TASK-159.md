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

In the Warden worktree `worktrees/M7/task-159-pr`, at base HEAD
`4fc7627d2c70e47166aee46b58484e79cab59100`, the following credential-free
command exited 0:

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

For candidate worktree `worktrees/M7/task-159-otel-config-pr` at HEAD
`54f9d857ec91d04020bacad96176a6da57b7f4d6`, the signed, read-only GET to
`/api/mcp` used `location[directory]` set to that URL-encoded worktree path.
It returned HTTP 200 and a matching `location.directory`; the `otel` status
was `null`/not determined. This value does not establish that the MCP was
disconnected or connected.

The returned evidence did not preserve the exact signed-GET client command
or its shell exit code; HTTP 200 is the response status, not a known shell
exit.

## Source-attributed configuration diagnostic

At candidate HEAD `7411237229ab1ccb817332cd926c9edc6d099e21`,
`/home/omos/bin/opencode2 --version` returned `opencode v2.7.0` (exit 0).
The following source filter was passed to `python3 -c` for each pipeline,
run from the named worktree root. In each command, `<filter below>` denotes
the complete Python program in the following block:

- Candidate `worktrees/M7/task-159-otel-config-pr`:

  ```sh
  set -o pipefail
  /home/omos/bin/opencode2 debug config |
    python3 -c '<filter below>'
  ```

  Exit 0.
- Base `worktrees/M7/task-160-backlog-state`:

  ```sh
  set -o pipefail
  /home/omos/bin/opencode2 debug config |
    python3 -c '<filter below>'
  ```

  Exit 0.

```python
import json,sys,re
rows=json.load(sys.stdin)
for row in rows:
 p=row.get("path","") if isinstance(row,dict) else ""
 if p.endswith("/worktrees/M7/task-159-otel-config-pr/opencode.jsonc"): label="candidate-own"
 elif p.endswith("/worktrees/M7/task-160-backlog-state/opencode.jsonc"): label="base-own"
 elif p.endswith("/Verteilter-Taschenrechner-Java/opencode.jsonc"): label="shared-ancestor"
 else: continue
 info=row.get("info",{})
 m=info.get("mcp",{}) if isinstance(info,dict) else {}
 servers=m.get("servers",{}) if isinstance(m,dict) else {}
 s=servers.get("otel") if isinstance(servers,dict) else None
 print(label+":")
 if not isinstance(s,dict): print("  otel: absent"); continue
 for k in ("type","command","cwd","protocol"):
  v=s.get(k,"<absent>")
  if k=="command":
   if isinstance(v,list): v=[re.sub(r"/home/[^/\\s\"]+","<redacted-path>",x) if isinstance(x,str) else x for x in v]
   elif isinstance(v,str): v=re.sub(r"/home/[^/\\s\"]+","<redacted-path>",v)
  print("  "+k+":",v)
```

Sanitized output:

```text
# Candidate pipeline
candidate-own:
  type: local
  command: ['scripts/run-otel-mcp.sh']
  cwd: ..
  protocol: legacy
shared-ancestor:
  type: local
  command: ['scripts/run-otel-mcp.sh']
  cwd: ..
  protocol: legacy

# Base pipeline
base-own:
  otel: absent
shared-ancestor:
  type: local
  command: ['scripts/run-otel-mcp.sh']
  cwd: ..
  protocol: legacy
```

The workspace `.opencode/opencode.json` source also contains an additional
OTel-style entry; its personal absolute command path is redacted.

The earlier in-memory aggregate filter reported that the candidate-native
entry was absent. That result lost source attribution and is superseded by
this diagnostic. Although the candidate's direct file contributes the entry
and the base's direct file does not, both worktrees inherit the same entry
from the shared ancestor; the workspace source adds another entry. These
shared sources contaminate an overall A/B configuration comparison. The
source-attributed output does not establish which configuration resolves for
a live connection or explain the candidate GET's `otel=null` result.

## User report

The user reports that both Java roots use `cwd: ".."` and start the MCP
cleanly. This remains separate from machine evidence: the canonical-root GET
reported `otel=connected`, while the candidate GET returned `otel` as
`null`/not determined. No `mcp list`, MCP launch, service/API runtime test, or
behavior red/green test has been performed; candidate runtime status remains
unresolved.
