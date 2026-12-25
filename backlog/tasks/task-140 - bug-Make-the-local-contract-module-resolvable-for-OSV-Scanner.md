---
id: TASK-140
title: '[bug] Make the local contract module resolvable for OSV-Scanner'
status: To Do
assignee:
  - warden
created_date: '2026-12-25 23:00'
updated_date: '2026-12-25 23:00'
labels: []
dependencies: []
references:
  - .github/workflows/osv-scanner.yml
type: bug
ordinal: 255000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Nach TASK-139 (PR #125, Merge 0c4b377) startet der OSV-Scanner-Workflow, scheitert aber im Post-Merge-Lauf auf main (Run 51854720293) im Job scan-scheduled → Step "Run osv-scanner-reporter" mit: Error during extraction: failed resolution for github/workspace/backend/operator-service/pom.xml ... version Maven:io.github.mcchaos:contract[Concrete:1.0.0]: not found. Ursache: `-r ./` scannt pom.xml mit Maven-Transitivauflösung; backend/, backend/operator-service/ und frontend/ hängen vom lokalen Reactor-Modul contract (io.github.mcchaos:contract:1.0.0) ab, das nicht in einem Remote-Repository existiert → Extraktion bricht ab. Fix: den gepinnten Reusable-Workflow google/osv-scanner-action/.github/workflows/osv-scanner-reusable*.yml@32d3cd482bdadfb38b186c0ad1b031902d55d932 (v2.7.1) in .github/workflows/osv-scanner.yml inlinen (Schritte 1:1, Pins identisch), vor dem Scan actions/setup-java (Java 25, temurin) und `./mvnw -B -ntp -DskipTests -pl contract -am install` ergänzen, damit contract lokal im ~/.m2 auflösbar ist. Kein --no-resolve, keine Excludes. Rolle: warden (.github/).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [ ] #1 OSV-Scanner-Workflow läuft auf main grün ohne Auflösungsfehler
- [ ] #2 Kein Scan-Verlust (kein --no-resolve, keine Excludes)
- [ ] #3 PR- und Push-Lauf des Workflows sind grün
<!-- AC:END -->
