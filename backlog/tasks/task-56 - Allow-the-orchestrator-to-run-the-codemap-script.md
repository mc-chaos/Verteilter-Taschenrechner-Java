---
id: TASK-56
title: Allow the orchestrator to run the codemap script
status: Done
assignee:
  - warden
created_date: '2026-12-13 22:28'
updated_date: '2026-12-13 22:38'
labels: []
milestone: m-5
dependencies: []
type: chore
ordinal: 140000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The human approved a host permission change: in opencode.jsonc and .opencode/oh-my-opencode-slim.json the orchestrator gets "*codemap.mjs*": "allow" under bash and shell. Effect: exactly the codemap script may be executed; it writes the codemap files, which the orchestrator may already write. All other shell commands stay denied as before.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 opencode.jsonc and .opencode/oh-my-opencode-slim.json allow *codemap.mjs* for the orchestrator in bash and shell
- [ ] #2 No other orchestrator permission is widened
- [ ] #3 Both files stay valid
<!-- AC:END -->
