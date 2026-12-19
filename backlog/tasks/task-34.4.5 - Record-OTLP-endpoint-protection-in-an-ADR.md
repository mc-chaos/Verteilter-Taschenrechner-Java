---
id: TASK-34.4.5
title: '[decision] Record OTLP endpoint protection in an ADR'
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
documentation:
  - docs/adr/ADR-014-authenticated-otlp-endpoint.md
parent_task_id: TASK-34.4
type: task
ordinal: 70000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: one accepted ADR records how the OTLP endpoint is protected and
supersedes ADR-006.

Scope: the ADR names the OTLP token path. The ADR fixes its own audience for the OTLP token and never the API token. The OTLP endpoint is machine-to-machine communication and carries no client scope; a valid token together with the own audience of the endpoint is required and no scope is assigned to the telemetry client and no scope is enforced. The ADR names the
collector authentication extension. The ADR records silent dropping of
telemetry without a valid token while calculation continues. The ADR defines
how a telemetry gap becomes visible in tests without breaking calculation in
line with conditions G3 and C7. The ADR explains ADR-006 as superseded and
names `superseded` as its new status in the record and in the index. The task
links the ADR file via `--doc` and the ADR names TASK-34.4.5 back.

Out of scope: implementation of collector authentication belongs to story
34.7. How the browser SDK obtains its token is a design question for story
34.5 under invariant I5. Changing the calculation behaviour on a missing
token is out of scope. Keeping the endpoint unauthenticated is out of scope.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The ADR file exists under docs/adr/ following the naming pattern of the ADR index.
- [x] #2 The ADR has the status accepted.
- [x] #3 The ADR names TASK-34.4.5 as its triggering task.
- [x] #4 The ADR is linked in the ADR index in docs/adr/README.md.
- [x] #5 The ADR fixes the OTLP token path with its own audience and names the collector authentication extension.
- [x] #6 The ADR records silent dropping of telemetry without a valid token and the test visibility of a telemetry gap and the superseded status of ADR-006.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: backlog
created: 2026-12-12 22:21
---
Decision by the human on 2026-12-12: the OTLP endpoint is machine-to-machine communication and carries no client scope. A valid token together with the own audience of the endpoint is required. No scope is assigned to the telemetry client and no scope is enforced. Acceptance criterion 5 and the description were adjusted to this decision.
---
<!-- COMMENTS:END -->
