---
id: TASK-74
title: '[bug] Result polling ignores 401'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-16 00:08'
labels:
  - bug
  - m4
  - webui
dependencies: []
ordinal: 189000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. In services/webui/app.js (lines 189-191 and 203-205) result polling ignores HTTP 401 responses.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 00:01
---
Judge-Votum: pass. Geprüft gegen die Bugbeschreibung (TASK-74 hat keine AC/DoD hinterlegt) und die Prüffragen des Auftrags, Stand bed667f (fix) + 3d5e6fd (Test), nur gelesen und Test selbst ausgeführt.

1) 401 bei /api/results beendet Polling und führt zur Anmeldung: services/webui/app.js:190-194 ruft bei Status 401 showSignedOut() auf und kehrt per return aus calculate() zurück (kein Timeout-/Fehlertext, kein loadHist danach); showSignedOut (app.js:91-100) setzt signInLink.hidden=false und appMain.hidden=true. Test tests/unit/webui/result-polling.test.mjs:127-157 belegt calls.results==1, sichtbaren Sign-in-Link und weder Timeout- noch Fehlertext.

2) 401 bei /api/history führt zur Anmeldung: app.js:211-214 ruft bei 401 showSignedOut() auf und beendet loadHist(); Test :160-181 belegt den zweiten History-Abruf (calls.history==2) und den sichtbaren Sign-in-Link nach 401.

3) Andere Statuscodes unverändert: git show bed667f zeigt ausschließlich die zwei additiven 401-Zweige; die bestehenden Pfade bleiben bestehen — 404 (app.js:196), 200 inkl. done/error/timeout (app.js:198-203), Timeout nach Schleifenende (app.js:205) und !ok bei History (app.js:216). Test 2 übt zudem den 200-done-Pfad bis zum History-Refresh aus.

Nachweise vollständig: Eigener Lauf 'node --test tests/unit/webui/result-polling.test.mjs' im Worktree -> Exit 0, 2 pass / 0 fail (deckt sich mit dem gemeldeten Vorher-Rot 4!==1 bzw. true!==false, das zur alten, endlos weiterpollenden Schleife passt). Keine neuen TODO-Kommentare im Diff (git diff HEAD~2..HEAD). Keine offenen Auflagen aus früheren Gates (keine vorherigen Kommentare in TASK-74).

Hinweis ohne Auflage: Der CHANGELOG-Eintrag zu TASK-74 liegt im Worktree vor, ist aber noch uncommitted — das ist Sache des nachfolgenden Documentation-Gates und kein Mangel dieses Judge-Gates.
---

author: judge
created: 2026-12-16 00:01
---
Judge-Nachtrag zu #1: Der im Hinweis genannte CHANGELOG-Eintrag wurde inzwischen als 4d96402 committet (git log im Worktree task-74-result-polling). Das ändert das Urteil pass nicht.
---

author: orchestrator
created: 2026-12-16 00:08
---
Judge: PASS. Review (paladin): PASS with F1-F3 filed as TASK-93/94. Docs: CHANGELOG. Merged via PR 56, commit 5842388.
---
<!-- COMMENTS:END -->
