---
id: TASK-3
title: 'M0: Remove template remnants'
status: Done
assignee:
  - warden
created_date: '2026-12-11 13:49'
updated_date: '2026-12-12 02:54'
labels: []
milestone: m-0
dependencies: []
references:
  - docs/concept.md
type: chore
ordinal: 3000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Remove Python template remnants and clean up the project base for Java.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 pyproject.toml examples/atdd-pricing/ fremde Voten unter review/ nicht benötigte Python-Hooks und .ruff_cache sind entfernt
- [ ] #2 VERSION ist als einzige Versionsquelle angelegt
- [ ] #3 .gitignore ist an ein Java-Projekt angepasst
<!-- AC:END -->

## Implementation Plan

<!-- SECTION:PLAN:BEGIN -->
pyproject.toml, examples/atdd-pricing und fremde review-Voten entfernen, VERSION anlegen, .gitignore anpassen
<!-- SECTION:PLAN:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-11 15:09
---
Judge: pass. Alle 3 Abnahmekriterien erfüllt und nachgeprüft (Löschungen, VERSION 0.1.0 als einzige Quelle, Java-.gitignore; doctor 12 ok/3 bekannte Hook-Fehler). Vote: review/judge/TASK-3.md
---
<!-- COMMENTS:END -->
