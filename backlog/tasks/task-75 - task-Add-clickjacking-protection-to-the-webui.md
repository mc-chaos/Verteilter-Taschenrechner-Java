---
id: TASK-75
title: '[task] Add clickjacking protection to the webui'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-15 17:40'
labels:
  - task
  - m4
  - security
  - webui
dependencies: []
ordinal: 190000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. nginx.conf (lines 70-77) lacks frame-ancestors CSP directive and X-Frame-Options header.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-15 17:40
---
Clickjacking-Schutz in services/webui/nginx.conf umgesetzt; PR 47 gemergt, alle Checks gruen
---
<!-- COMMENTS:END -->
