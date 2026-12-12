---
id: TASK-22
title: 'M1.4: Hardening and proof'
status: Done
assignee: []
created_date: '2026-12-11 16:44'
updated_date: '2026-12-12 15:42'
labels: []
milestone: M1
dependencies: []
references:
  - docs/SPECS.md
type: feature
ordinal: 22000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Hardened containers (non-root, read-only, tmpfs, no capabilities), E2E with Robot Framework against a fresh Compose stack, observability tests via OTLP, documentation updated.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 E2E-Tests grün gegen den frischen Stack
- [x] #2 Observability-Test grün
- [x] #3 CHANGELOG aktualisiert
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 15:41
---
Judge-Votum: fail-mit-Auflagen (review/judge/TASK-22.md, Stand a93d87c). #1 E2E erfüllt: eigener Robot-Lauf Exit 0, 4/4 tests passed. #2 Observability erfüllt: eigener Lauf von tests/observability/trace_propagation.sh Exit 0, Trace ee4f46002eab8aa722aa7ecee0b3ddbe frontend->backend, corrId als Span-Attribut (CalculationController.java:94-95). #3 CHANGELOG NICHT erfüllt: git diff ae97992..HEAD -- CHANGELOG.md leer, kein M1.4-Eintrag unter Unreleased (CHANGELOG.md:9). Auflage A1: CHANGELOG.md um M1.4 ergänzen (ca122b7, df3c231, 7ad9a5a, a93d87c); danach pass ohne Neu-Prüfung von #1/#2. Keine offenen Auflagen aus früheren Gates; keine neuen TODOs.
---

author: judge
created: 2026-12-12 15:42
---
Judge-Votum (Neuprüfung): pass (ersetzt fail-mit-Auflagen, review/judge/TASK-22.md, Stand 7e5c43f). Auflage A1 geschlossen: Commit 7e5c43f (Role: governance) ergänzt fünf Unreleased-Einträge zu M1.4 in CHANGELOG.md — Correlation-ID-Tagging (:34), Trace-Propagation-Nachweis (:36), Collector-Debug detailed (:55), Cleanup-CLI-Härtung (:70), 16-Hex-W3C-Span-ID (:73); Beleg git diff ae97992..HEAD -- CHANGELOG.md. Damit #3 erfüllt. #1/#2 nicht erneut geprüft (seit a93d87c nur CHANGELOG.md und das Votum geändert), Nachweise aus dem Erstvotum gelten unverändert. Keine offenen Auflagen.
---
<!-- COMMENTS:END -->
