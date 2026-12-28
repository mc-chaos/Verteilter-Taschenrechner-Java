---
id: TASK-156.3.5
title: 'Walking skeleton: compose stack with H2 Artemis OTel Collector and nginx'
status: To Do
assignee: []
created_date: '2026-12-28T15:54:46Z'
labels: []
milestone: m-7
dependencies:
  - TASK-156.3.2
  - TASK-156.3.3
  - TASK-156.3.4
references:
  - docs/SPECS.md
  - docs/architecture.md
  - docs/adr/ADR-001-h2-instead-of-hbase.md
  - docs/adr/ADR-008-activemq-artemis.md
parent_task_id: TASK-156.3
type: feature
ordinal: 280000
workflow_history:
  - at: '2026-12-28T15:54:47Z'
    status: To Do
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Walking skeleton runtime stack (TASK-156.3.5): podman-compose stack with backend frontend h2 artemis otel-collector and webui/nginx; H2 TCP server with own non-default credentials; Artemis with own non-default credentials; OTel collector exporting outbound to otel-tui and otel-mcp; only nginx publishes a port; secrets and credentials stay out of the repository; compose config validates.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 podman compose config validates the walking skeleton stack with services backend frontend h2 artemis otel-collector and webui
- [ ] #2 Only webui publishes a host port and all other services are reachable only inside the compose network
- [ ] #3 H2 and Artemis use own non-default credentials from untracked local configuration with no secrets in the repository
- [ ] #4 OTel collector receives OTLP through nginx and exports outbound without an inbound collector host port
- [ ] #5 Compose and configuration tests are green and PR is merged with main synced 0 0
<!-- AC:END -->
