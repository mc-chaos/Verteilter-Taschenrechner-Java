---
id: TASK-81
title: '[decision] Dismiss the two CodeQL CSRF alerts or reconfigure CSRF'
status: Done
assignee:
  - Mensch
created_date: '2026-12-15 17:31'
updated_date: '2026-12-15 19:30'
labels: []
dependencies: []
ordinal: 196000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
PR #45 ist bis auf CodeQL gruen. CodeQL meldet 2 neue High-Alerts java/spring-disabled-csrf-protection in backend SecurityConfig und OperatorSecurityConfig. Bei zustandslosen Bearer-Token-APIs ist CSRF-Deaktivierung ueblich. Option a: Alerts als won't fix/false positive schliessen (Freigabe noetig). Option b: CSRF anders konfigurieren (Risiko).
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 19:30
---
Decision: the two CodeQL CSRF alerts (353, 354) closed as false positive (stateless bearer-only, browser BFF chain keeps CSRF); PR 45 merged (6f6e87e).
---
<!-- COMMENTS:END -->
