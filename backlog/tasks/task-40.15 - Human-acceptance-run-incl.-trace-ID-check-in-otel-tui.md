---
id: TASK-40.15
title: Human acceptance run incl. trace ID check in otel-tui
status: Done
assignee:
  - Mensch
created_date: '2026-12-13 11:51'
updated_date: '2026-12-19 12:45'
labels: []
milestone: m-5
dependencies:
  - TASK-40.13
parent_task_id: TASK-40
type: task
ordinal: 90000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
The last acceptance step: a human runs the four rounds and checks the trace ID behaviour in otel-tui.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 A human runs the four rounds and verifies the trace ID behaviour in otel-tui
- [x] #2 The single trace per run and the global rotation are confirmed by the human
- [x] #3 The acceptance result is recorded in TASK-40
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: Mensch
created: 2026-12-19 12:44
---
Mensch-Entscheidung 2026-12-19: Abnahme-Lauf erfolgt - vier Runden gerechnet, Trace-ID-Verhalten in otel-tui geprüft; ein Trace pro Lauf und globale Rotation bestätigt.
---
<!-- COMMENTS:END -->
