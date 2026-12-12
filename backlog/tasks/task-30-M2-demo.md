---
id: TASK-30
title: 'M2: demo'
status: Done
assignee: []
created_date: '2026-12-12 01:34'
updated_date: '2026-12-12 01:48'
labels: []
dependencies: []
ordinal: 30000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Run and present the demo of the distributed calculator: the full stack, the WebUI, a demo script and screenshots/evidence.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-12 01:41
---
Judge-Votum: pass. Gepruefter Stand: worktrees/m2-demo, Branch M2/demo, HEAD 567642f (be948ff scripts/demo.sh, 567642f README/CHANGELOG). Eigener Lauf bash scripts/demo.sh -> Exit 0, 12x PASS, history count 10, DEMO: all checks passed (deckt sich mit tmp/validator/20261212-023924-task30/demo.log, verify.log BUILD SUCCESS 43 Tests, compose config Exit 0). Alle abgeleiteten Kriterien (keine AC im Backlog hinterlegt) erfuellt: vier Operatoren, Negative/Trunkierung, 40-stelliger Operand (...1112), gueltiges Null-Ergebnis 0, Fehlerfaelle 400 INVALID_OPERAND/OPERAND_TOO_LONG, History 10, WebUI/Full Stack erreichbar, Evidence ueber Logs+README-Beispiel (README.md:74-104, CHANGELOG.md:39-41), keine neuen TODOs. Keine offenen Auflagen aus frueheren Gates. Vollstaendiges Votum: review/judge/TASK-30.md im Worktree m2-demo.
---
<!-- COMMENTS:END -->
