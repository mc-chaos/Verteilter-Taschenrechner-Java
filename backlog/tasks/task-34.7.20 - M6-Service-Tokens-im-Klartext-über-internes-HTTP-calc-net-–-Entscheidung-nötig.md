---
id: TASK-34.7.20
title: >-
  M6: Service-Tokens im Klartext über internes HTTP (calc-net) – Entscheidung
  nötig
status: Done
assignee:
  - Mensch
created_date: '2026-12-14 20:51'
updated_date: '2026-12-15 14:01'
labels: []
dependencies: []
parent_task_id: TASK-34.7
priority: medium
type: bug
ordinal: 166000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Devil-Gate TASK-34.7 (paladin) FAIL: Service-Tokens im Klartext über internes HTTP (calc-net) – mTLS oder dokumentierte Vertrauensannahme; dem Menschen zuweisen. Entscheidung nötig (Mensch).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Entscheidung dokumentiert: mTLS oder explizit dokumentierte Vertrauensannahme
- [x] #2 Gewählter Schutz umgesetzt oder als Risiko formal akzeptiert
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: governance
created: 2026-12-15 13:57
---
Governance-Prüfung (Worktree worktrees/M4/task-34-authentication): AC1 belegt — docs/adr/ADR-015-mtls-between-services.md (Status accepted, TASK-34.7.20) dokumentiert Entscheidung: mTLS für WebUI->Frontend (entschieden), Frontend->Backend (SOAP), Backend->Operatoren; Trust-Assumption für IdP/OTLP/H2/Artemis auf isoliertem calc-net explizit dokumentiert. AC2 NICHT vollständig belegt — ADR-015 vermerkt 'WebUI (nginx) to frontend — decided, implementation pending' (nginx proxy noch http://frontend:8080, kein TLS-Listener frontend, kein webui-Leaf in mtls-init.sh); andere Hops teilweise umgesetzt (mTLS-Mounts/Config vorhanden), aber AC2 als Ganzes nicht abgeschlossen/formal abgeschlossen. Entscheidung/Restumsetzung bleibt beim Menschen (@Mensch). Status bleibt offen.
---

author: governance
created: 2026-12-15 14:00
---
Nachweis AC2: webui zu frontend ist HTTPS mit mTLS (frontend-proxy.conf:7,15-21; frontend client-auth: need; webui-Leaf aus entrypoint.sh). J3-Nachweis: docs/nachweise/TASK-34.7.20.md (5/5 PASS, Log .tmp/mtls-runtime-proof.log).
---
<!-- COMMENTS:END -->
