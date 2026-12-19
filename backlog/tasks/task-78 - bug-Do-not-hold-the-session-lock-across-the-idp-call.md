---
id: TASK-78
title: '[bug] Do not hold the session lock across the idp call'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-15 21:32'
labels:
  - bug
  - m4
  - auth
  - performance
dependencies: []
ordinal: 193000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. BffSessionService.java (lines 74 and 97) holds the session lock across the IdP call and HttpTokenRefreshClient has no timeout.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-15 20:59
---
Judge: pass (PASS)

Geprüft gegen Worktree worktrees/M4/task-78-session-lock, HEAD b46827c (fix 5526d7a smith, Test b46827c prover). Der Task hat keine AC/DoD; geprüft gegen die Task-Beschreibung (kein Session-Lock über dem IdP-Call, HttpTokenRefreshClient-Timeout), die Prüffragen des Auftraggebers und die Judge-Checkliste. Keine Vorab-Voten/Auflagen im Task offen (backlog task TASK-78 ohne Kommentare vor diesem Votum). Keine neuen TODO-Kommentare in den geänderten Dateien (grep ohne Treffer). Dokumentation: kein Doku-Mangel für dieses Gate; das Doku-Gate (chronicler) folgt in der Kette Test -> Judge -> Devil -> Review -> Documentation -> Merge noch separat.

Befunde je Prüffrage:
1. IdP-Call außerhalb des Session-Locks: erfüllt. BffSessionService.java:89-119 synchronized(lock) nur für Lesen/Entscheiden/Marker; refreshClient.refresh(refreshCredential) in Zeile 122 außerhalb jedes synchronized; erneutes synchronized(lock) erst zum Anwenden (123) bzw. zum Fehlerpfad (156). Nachweis Test aRefreshHangingAtTheIdpDoesNotBlockASecondAccessToTheSameSession (BffSessionServiceConcurrencyTest.java:126-178): IdP hängt an CountDownLatch, zweiter Zugriff antwortet binnen 2000 ms (SECOND_ACCESS_BOUND_MILLIS, Zeile 163), bevor der erste Refresh freigegeben wird.
2. Nur ein Refresh / keine doppelte Verbuchung: erfüllt. In-Flight-Marker refreshesInFlight (BffSessionService.java:56) wird unter dem Lock per add gesetzt (Zeile 110); schlägt das add fehl, liefert der zweite Request mit den aktuellen Tokens ACTIVE zurück (Zeile 116) und ruft den IdP nicht. Nur der Marker-Inhaber bucht: applyRefresh/recordRefresh ausschließlich im zweiten synchronized-Block nach Re-Read (Zeilen 126-153) mit Doppel-Check canRefresh (131), rolesChanged (134), idTokenIssuerMatches (141) gegen den aktuellen Record; destroy bei null (127-129). finally entfernt den Marker in jedem Ausgang (Zeilen 167-169) - auch bei Timeout/Fehler, der nächste Request darf erneut versuchen. Nachweis: concurrentRequestsAtTheRefreshThresholdRefreshOnceAndDoNotFail (BffSessionServiceConcurrencyTest.java:91-123) assertet refreshes==1 (Zeile 122) und bleibt grün.
3. Timeout echt begrenzt: erfüllt. HttpTokenRefreshClient.java:34 CALL_TIMEOUT=5s; Aufruf auf Virtual Thread (Zeile 94), FutureTask.get mit 5s-Deadline (Zeile 96), bei Timeout cancel(true) = Interrupt des Workers (Zeile 98) und ResourceAccessException/SocketTimeoutException (99-101); InterruptedException-Pfad ebenso cancel+Interrupt-Wiederherstellung (102-105). Der Aufrufer wartet also auch dann höchstens ~5s, wenn der Transport den Interrupt ignorierte. Timeout wird in refresh() als RefreshFailedException gewrappt (71-72) und im Service als transienter Fehler ohne Session-Ende behandelt (BffSessionService.java:162-165, isInvalidGrant falsch). Nachweis: theRefreshCallGivesUpOnASilentIdpInsteadOfWaitingForever (HttpTokenRefreshClientTest.java:97-144) gegen echten schweigenden HttpServer; Klassenlaufzeit 5,422s in meiner Nachprüfung passt zur 5s-Deadline (nicht zur 10s-Testschranke).
4. Nachweise vollständig: erfüllt. Vom Judge selbst nachgefahren im Worktree: (a) ./mvnw -pl frontend test -Dtest=BffSessionServiceConcurrencyTest,HttpTokenRefreshClientTest -> Tests run: 7, Failures: 0, Errors: 0, Exit 0. (b) ./mvnw -pl frontend test -> Tests run: 153, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS, Exit 0 - deckungsgleich mit dem vorgelegten Nachweis (153 Tests). Commits 5526d7a/b46827c mit Role-Trailern smith/prover, git diff --check ohne Befund.

Urteil: PASS. Keine Auflagen. Nichts geändert außer diesem Votum (keine Code-/Teständerungen durch den Judge).
---

author: orchestrator
created: 2026-12-15 21:32
---
Test gate: ./mvnw -pl frontend test 155/155 green. Judge: PASS. Review (paladin): FAIL (F1 blocker), fixed via isSameSession/loadOrGone/volatile; re-review PASS with F7-F9 filed as TASK-84, TASK-85, TASK-86. Docs: CHANGELOG. Merged via PR 53, commit 1d0c30c.
---
<!-- COMMENTS:END -->
