---
id: TASK-34.7.21
title: 'F1: ADR-015/security.md behaupten nginx→frontend-mTLS ohne Umsetzung'
status: Done
assignee: []
created_date: '2026-12-14 21:45'
updated_date: '2026-12-14 21:55'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: high
type: bug
ordinal: 168000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
ADR-015 und docs/security.md behaupten nginx→frontend-mTLS, der nicht existiert. Evidenz: nginx.conf:85-117 proxyt http://frontend:8080; frontend hat keinen TLS-Listener; webui-Leaf kommt vom Renewal-Daemon, nicht von mtls-init.sh.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-14 21:55
---
ADR-015/security.md korrigiert (nginx-Hop als pending), Commit 7aa4962
---
<!-- COMMENTS:END -->
