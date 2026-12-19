---
id: TASK-108
title: Fix the xxe canary test on the soap client side
status: Done
assignee: []
created_date: '2026-12-17 18:09'
updated_date: '2026-12-18 07:47'
labels:
  - security
  - soap
  - m4
dependencies: []
type: task
ordinal: 223000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1 of TASK-95: frontend SoapClientConfigXxeTest.java:40 uses a DOCTYPE named envelope while the root element is Envelope, so Xerces aborts at the root start tag before resolving the entity; the canary test can pass for the wrong reason. Rename the DOCTYPE to the real root name, assert the DOCTYPE rejection reason and add a permissive-parser counterproof like the backend guard. Also consider F3/F4 of TASK-95: redundant afterPropertiesSet in the bean, version-brittle exact error text.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 21:07
---
Review: PASS (paladin, round 3). F6 and F7 are fixed: the backend message factory test now uses findDoctypeRejectionInChain with the DOCTYPE pattern instead of the concatenated cause chain, and the stderr debug output is gone without losing coverage. Test gate: frontend 179/179, backend WebServiceConfigMessageFactoryTest 3/3. Open LOW items: F1 residual regex breadth (fallback to the primary message), F8 backend parameter-entity/XInclude test gap (follow-up TASK-122), F9 duplicated DOCTYPE helpers between frontend and backend tests (optional).
---

author: judge
created: 2026-12-18 06:57
---
Judge: PASS – Bewertet wurde ausschließlich der Diff origin/main..HEAD (HEAD 7f3ce18). Hauptfinding F1 aus TASK-95 ist geschlossen: Der DOCTYPE trägt jetzt den echten Wurzelnamen soapenv:Envelope (SoapClientConfigXxeTest.java:62, 89, 113); der Ablehnungsgrund wird per Muster geprüft (Z. 152-154, 225-227) und der versionsbrüchige exakte Text ist entfernt (F4 geschlossen). Permissive-Parser-Gegenproben sind vorhanden: parseWithoutProtection für General Entity (Z. 65-68), Parameter Entity (Z. 95-98) und externe DTD (Z. 116-119) sowie parseWithXInclude (Z. 170-173); zusätzliche Tests für Parameter-Entity und XInclude (Z. 74-101, 158-206). Der Backend-Test nutzt findDoctypeRejectionInChain statt der konkatenierten Cause-Kette (WebServiceConfigMessageFactoryTest.java:76-79, 125-141). Testnachweis selbst ausgeführt: Frontend gesamt 179/179 grün (0 Fehler, 0 Skip), Backend WebServiceConfigMessageFactoryTest 3/3 grün. Nicht blockierend offen: Restbreite des Regex mit Fallback auf die Primärmeldung (LOW), doppelte DOCTYPE-Helper zwischen Frontend und Backend (optional), Backend-Lücke für Parameter-Entity/XInclude als TASK-122 angelegt. F3 (afterPropertiesSet, SoapClientConfig.java:57) bleibt unverändert; der Task fordert nur ein Consider und das Review hat PASS gegeben.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
