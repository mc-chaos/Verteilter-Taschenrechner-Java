---
id: TASK-59
title: Decide how to enforce the token type for OTLP
status: Done
assignee:
  - Mensch
created_date: '2026-12-14 03:22'
updated_date: '2026-12-18 19:28'
labels: []
dependencies: []
type: task
ordinal: 143000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
TASK-34.7.8 found that the otelcol oidcauthextension 0.167.0 (go-oidc) does not check the token type, so VC-7 (reject an id_token at the OTLP endpoint) is not reachable with this extension. Decide: (a) accept and document the deviation, covering the risk by audience and scope instead, (b) pin or replace the extension, (c) mint the OTLP token with a distinct audience or scope that an id_token cannot carry.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Decision recorded in the task
- [x] #2 Fine concept or ADR updated accordingly
- [x] #3 TASK-34.7.8 unblocked
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-14 07:56
---
Decision: (C) mint the OTLP token with a distinct audience or scope that an id_token cannot carry, and let the collector enforce that instead of the token type.
---

author: warden
created: 2026-12-14 08:07
---
AC2 evidence 2026-12-14: the option (c) documentation is committed as c948057 'docs(m4): enforce the OTLP token type via audience' (FR-48 and FR-52 exception, ADR-014, concept and fine concepts). TASK-34.7.8 is closed as Done; its id_token rejection is proven by the missing otlp-collector audience (HTTP 401, accepted-spans delta 0) with the collector log 'expected audience otlp-collector got [frontend]'. Status of this task not changed (owner: human).
---

author: Mensch
created: 2026-12-18 19:28
---
Human confirmed: close as Done. Decision remains (C) mint the OTLP token with a distinct audience or scope; evidence in the warden comment.
---
<!-- COMMENTS:END -->
