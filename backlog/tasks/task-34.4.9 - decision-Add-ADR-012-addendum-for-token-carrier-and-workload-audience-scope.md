---
id: TASK-34.4.9
title: '[decision] Add ADR-012 addendum for token carrier and workload audience scope'
status: Done
assignee: []
created_date: '2026-12-14 11:44'
updated_date: '2026-12-14 21:25'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.4
type: task
ordinal: 145000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Add a dated addendum to ADR-012 (status stays accepted). Record the physical token carrier on the SOAP hop and the JMS hop and the concrete audience and scope per workload as decided in the M4 fine concept. Do not make a new decision.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 ADR-012 contains a dated addendum that records the physical token carrier on the SOAP hop and the JMS hop
- [x] #2 The addendum records the concrete audience and scope per workload
- [x] #3 ADR-012 keeps status accepted and the addendum names the fine concept as source
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
created: 2026-12-14 21:24
---
2026-12-14: Nachtrag in docs/adr/ADR-012-token-propagation-service-to-service.md (Worktree worktrees/M4/task-34-authentication, Abschnitt 'Nachtrag: Token carrier and workload audience/scope', Status bleibt accepted) ergaenzt: SOAP Authorization-Bearer-Transportheader, JMS ohne Bearer-Token (Broker-Credentials + HMAC-MAC), OTLP-Collector-Audience otlp-collector (TASK-59 Option c, oidcauthextension prueft Audience/Issuer, kein Scope/typ), konkrete Audience/Scope je Workload (operator:invoke bindend), IdP-Secrets pro Workload getrennt (B1). Status nicht veraendert - Done setzt der Orchestrator nach Pruefung.
---
<!-- COMMENTS:END -->
