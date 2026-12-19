---
id: TASK-122
title: >-
  Add parameter-entity and XInclude guard tests to the backend message factory
  test
status: Done
assignee: []
created_date: '2026-12-17 21:01'
updated_date: '2026-12-18 08:33'
labels:
  - m4
dependencies: []
ordinal: 237000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
From the TASK-108 review round 2 (F8, low): WebServiceConfigMessageFactoryTest covers only general external entities, while the frontend SoapClientConfigXxeTest now covers parameter entities, XInclude and billion laughs. Both use the same SaajSoapMessageFactory configuration, so the protection is identical but the backend has a test gap for regressions. Add parameter-entity and XInclude guard tests (with a permissive control parser as counterproof) or a comment explaining why the frontend tests suffice.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-18 08:33
---
Merged via PR #85 (M4/task-122-message-factory-guards → main), merge commit dcb0604.
---
<!-- COMMENTS:END -->
