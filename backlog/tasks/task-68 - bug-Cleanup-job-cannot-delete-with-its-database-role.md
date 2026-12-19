---
id: TASK-68
title: '[bug] Cleanup job cannot delete with its database role'
status: Done
assignee: []
created_date: '2026-12-15 15:04'
updated_date: '2026-12-15 19:30'
labels:
  - bug
  - m4
  - cleanup
dependencies: []
ordinal: 183000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. In podman-compose.yml (lines 120-124) the cleanup job runs with FRONTEND_CALC which lacks DELETE permission. The trigger fails and retention is ineffective.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-15 19:30
---
CLEANUP_CALC role with SELECT/UPDATE/DELETE; PR 48 merged (c8e17a1).
---
<!-- COMMENTS:END -->
