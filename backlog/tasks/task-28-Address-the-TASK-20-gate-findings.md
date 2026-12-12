---
id: TASK-28
title: Address the TASK-20 gate findings
status: Done
assignee: []
created_date: '2026-12-12 00:18'
updated_date: '2026-12-12 00:40'
labels: []
dependencies: []
ordinal: 28000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
F1: encodeURIComponent for the correlationId in services/webui/app.js. F4: Java unit tests under src/test. F5: ReplyConsumer half-initialized connection on start() failure and duplicate correlation ids overwriting pending entries.
<!-- SECTION:DESCRIPTION:END -->
