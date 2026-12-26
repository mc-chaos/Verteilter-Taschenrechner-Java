---
id: TASK-141
title: '[bug] Raise the OSV-Scanner Python example dependency bounds'
status: Done
assignee:
  - chronicler
created_date: '2026-12-26 12:00'
updated_date: '2026-12-26 02:00'
labels: []
dependencies: []
references:
  - .agents/skills/rf-setup/assets/examples/requirements.txt
  - .github/workflows/osv-scanner.yml
type: bug
ordinal: 256000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Der OSV-Scanner-Push-Lauf auf main (Run 51877890666, Commit aae1c31) meldet 7 bekannte Schwachstellen (2 High, 5 Medium, 0 Critical) für 2 PyPI-Pakete aus `.agents/skills/rf-setup/assets/examples/requirements.txt`:
- docutils 0.9.1 (GHSA-c3cf-rq9c-2hg9 CVSS 8.2, GHSA-v94f-35v7-v735 6.1; Fix 0.23.1)
- requests 2.9.2 (PYSEC-2018-28 7.5, PYSEC-2023-74 6.1, PYSEC-2026-1872 5.3, PYSEC-2026-1873 5.6, PYSEC-2026-2275 5.5; Fix-Versionen bis 2.33.0)
Ursache: Die Beispiel-Requirements enthalten nur Untergrenzen (`robotframework>=7.3`, `robotframework-requests>=0.9.7`, `robotcode[all]>=2.8`) und keine Constraints; der Scanner löst Transitivabhängigkeiten auf Minimalversionen auf. Fix: Untergrenzen/Constraints in der Datei anheben (z. B. `requests>=2.33.0`, `docutils>=0.23.1` bzw. passende Mindestversionen), sodass der OSV-Scanner-Push-Lauf auf main grün wird, ohne echte Scans oder Packages zu unterdrücken.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 `.agents/skills/rf-setup/assets/examples/requirements.txt` enthält Untergrenzen/Constraints, die die gemeldeten verwundbaren Versionen (requests < 2.33.0, docutils < 0.23.1) ausschließen
- [x] #2 Der OSV-Scanner-Push-Lauf auf main ist grün (keine offenen Findings für die Datei), ohne --no-resolve, Excludes oder Ignore-Regeln
- [x] #3 Kein Scan-Verlust: der Scanner scannt die Datei weiterhin
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: orchestrator
created: 2026-12-26 02:00
---
Nachweis: PR #127 (M5/task-141-osv-python-example-bounds) gemergt, Merge-Commit b9d2664 (Commits 110e124, 4ad7ddb). Python-Example-Dependency-Bounds (requests/docutils/certifi/idna) angehoben. OSV-Scanner Push-Lauf auf main 51880185127 = success (scan-scheduled grün, scan-pr grün).
---
<!-- COMMENTS:END -->
