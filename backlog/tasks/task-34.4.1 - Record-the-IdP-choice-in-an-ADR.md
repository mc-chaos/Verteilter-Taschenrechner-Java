---
id: TASK-34.4.1
title: '[decision] Record the IdP choice in an ADR'
status: Done
assignee:
  - '@governance'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
documentation:
  - docs/adr/ADR-010-rauthy-as-identity-provider.md
parent_task_id: TASK-34.4
type: task
ordinal: 66000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Outcome: one accepted ADR records the identity provider choice for M4.

Scope: the ADR names the chosen IdP and the rejected alternatives. The spike
evidence for Rauthy 0.38.3 was delivered in TASK-34.1.1.3 and
TASK-34.1.1.4. The comparison with Keycloak is marked expressly as research
and not as a spike. The Kanidm candidate is outdated because the human
switched the spike candidate from Kanidm to Rauthy and the Kanidm spikes
TASK-34.1.1.1 and TASK-34.1.1.2 were superseded without an end-to-end result.
The ADR records that the IdP runs in compose and that the login page of the
IdP is the sign-in page. The ADR also records the result of TASK-34.4.6 on
RS256 configuration or a custom decoder because condition G2 requires that
proof before the IdP choice. The task links the ADR file via `--doc` and the
ADR names TASK-34.4.1 back.

Out of scope: implementation of the IdP in compose belongs to story 34.7. A
custom login page in the WebUI is out of scope. A Keycloak spike is out of
scope and must not be claimed. The SPEC delta belongs to story 34.3 and the
design belongs to story 34.5.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The ADR file exists under docs/adr/ following the naming pattern of the ADR index.
- [x] #2 The ADR has the status accepted.
- [x] #3 The ADR names TASK-34.4.1 as its triggering task.
- [x] #4 The ADR is linked in the ADR index in docs/adr/README.md.
- [x] #5 The ADR names the chosen IdP and the rejected alternatives and states that the Kanidm candidate is outdated.
- [x] #6 The ADR marks the Keycloak comparison as research only and records the IdP in compose with the IdP login page as the sign-in page.
<!-- AC:END -->
