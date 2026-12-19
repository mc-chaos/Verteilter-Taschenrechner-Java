---
id: TASK-130
title: X-Forwarded-For am Edge-Proxy setzen und vertrauenswürdig auswerten
status: Done
assignee: []
created_date: '2026-12-19 09:22'
updated_date: '2026-12-19 10:02'
labels: []
dependencies: []
priority: high
type: enhancement
ordinal: 245000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Der Edge-Proxy setzt kein X-Forwarded-For (services/webui/nginx.conf setzt nur Host und Connection; bestätigt durch die Notiz in TASK-38.3). Solange das so ist, kann das Frontend die echte Client-Adresse nicht vertrauenswürdig bekommen - die Council-Option F2:A wäre erst nach einer Proxy-Änderung sicher. Umsetzung TDD: (1) nginx: in den /api/- und OTLP-Locations `proxy_set_header X-Forwarded-For $remote_addr;` (überschreiben, nie durchreichen); (2) Frontend: Client-Adresse daraus beziehen, nur wenn die Anfrage vom eigenen Proxy kommt; (3) Tests für Spoofing (Header vom Client wird ignoriert).
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 nginx setzt in den /api/- und OTLP-Locations X-Forwarded-For auf $remote_addr (überschreibt, reicht nie durch).
- [x] #2 Das Frontend bezieht die Client-Adresse nur aus dem Header, wenn die Anfrage vom eigenen Proxy kommt.
- [x] #3 Ein Spoofing-Test belegt: ein vom Client gesetzter X-Forwarded-For-Header wird ignoriert.
- [x] #4 Die Umsetzung ist TDD: Test zuerst rot, dann grün.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-19 09:42
---
Umsetzung gemergt: PR #110 (Merge-Commit 48996ce): nginx setzt X-Forwarded-For jetzt in /api/ und /otlp/ auf $remote_addr (überschreibt, reicht nie durch). Test tests/unit/nginx-xff.bats: statische Prüfung + Laufzeit-Spoofing-Probe, 3/3 grün, ShellCheck grün, TDD (erst rot belegt). AC2 (Frontend-Trust-Boundary): im Frontend gibt es aktuell keinen Consumer der Client-Adresse - die Prüfung ist derzeit nicht anwendbar und bleibt offen, bis ein Consumer existiert.
---

author: smith
created: 2026-12-19 10:02
---
AC2 umgesetzt: PR #112 (Merge-Commit b7d6c68). clientAddress() vertraut X-Forwarded-For nur, wenn der unmittelbare Peer ein vertrauenswürdiger Proxy ist; ein gefälschter Header von einem direkten Peer wird ignoriert. 6 neue node-Tests, alle WebUI-Tests 22/22 grün.
---
<!-- COMMENTS:END -->
