---
id: TASK-34.7.25
title: 'F5: Login-Access-Token im Test nur mit gemocktem JwtDecoder geprüft'
status: Done
assignee: []
created_date: '2026-12-14 21:46'
updated_date: '2026-12-14 21:55'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: low
type: bug
ordinal: 172000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Login-Access-Token wird im Test nur mit gemocktem JwtDecoder geprüft (OidcLoginIssuerTest:72-73); keine echte Token-Validierung.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 21:55
---
Login-Token-Test mit echtem NimbusJwtDecoder + Produktionsvalidatoren, Commit 1db38e7
---
<!-- COMMENTS:END -->
