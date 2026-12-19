---
id: TASK-34.7.5.6.1
title: '[bug] /api/calculate returns 503 on the SOAP hop in the real session path'
status: Done
assignee:
  - '@smith'
created_date: '2026-12-14 13:39'
updated_date: '2026-12-14 14:53'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.7.5.6
type: bug
ordinal: 154000
---

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 the calculation over the SOAP hop succeeds with a valid session
- [x] #2 the frontend does not map a valid backend response to 503
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: @smith
created: 2026-12-14 13:44
---
BLOCKED (smith): Root cause is outside the smith write scope. The SOAP hop itself succeeds (backend stores the row, H2 shows done/6 at 14:39:56). The backend then fails publishing the JMS reply: scripts/idp-bootstrap.py:130 writes /run/bootstrap/jms-hmac-slots.properties with mode 0400 root:root, while backend and frontend run as 1001:1001 (podman-compose.yml). JmsHmacSigner.sign() cannot read the file, the SOAP endpoint returns 500 and the frontend maps it to 503. Proof: a throwaway container with the same volume and --user 1001:1001 gets 'Permission denied'; Artemis calculator.results shows 0 messages added. Fix belongs to scripts/idp-bootstrap.py (mode/owner) or the volume mount, not to frontend/backend code.
---

author: warden
created: 2026-12-14 13:49
---
warden: Root cause confirmed on the consumer side, not in the script mode. idp-bootstrap runs with userns keep-id:uid=1001,gid=1001, so it writes the 0400 bootstrap files as container 1001 = invoking host user. frontend and backend ran in the default rootless namespace, where the same file appears root:root 0400; container 1001 therefore cannot read it (JmsHmacSigner fails -> SOAP 500 -> frontend 503). Fix: userns_mode keep-id:uid=1001,gid=1001 on frontend and backend in podman-compose.yml. scripts/idp-bootstrap.py keeps mode 0400 (least privilege); no owner/mode widening needed. Verification: transport suite calculations now return 200 done (no 503). Remaining finding outside this task: /api/results returns result as a JSON string while transport_e2e.robot Verify Result expects a bare number.
---

author: orchestrator
created: 2026-12-14 14:53
---
Nachweis (Auftrag): Transport-Suite 3/3 grün (tests/e2e/m4/run.sh transport), Commit bea3f9d (test(e2e): harden m4 login and transport browser proofs, Branch M4/task-34-authentication). Task-Kommentar #2: Berechnungen liefern 200 done (kein 503) nach userns-keep-id-Fix. AC1 (SOAP-Hop mit gültiger Session erfolgreich) und AC2 (kein Mapping gültiger Antwort auf 503) belegt.
---
<!-- COMMENTS:END -->
