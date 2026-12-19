---
id: TASK-77
title: '[bug] Guard load and endSession against an invalidated session'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-15 22:08'
labels:
  - bug
  - m4
  - auth
dependencies: []
ordinal: 192000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. BffSessionFilter.java (line 31) and BffSessionService.java (lines 75 and 250-257) do not guard load and endSession against an already invalidated session.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-15 21:42
---
Judge-Gate TASK-77: pass

Geprüft gegen die Task-Beschreibung (keine AC/DoD definiert; Maßstab: die drei genannten Stellen BffSessionFilter.java:31, BffSessionService.load/endSession gegen bereits invalidierte Session).

1) load abgesichert: BffSessionService.java:79-86 fängt IllegalStateException von getAttribute und liefert null statt 500. Test loadOfAnAlreadyInvalidatedSessionReturnsNull (BffSessionServiceTest, MockHttpSession.invalidate()) grün.
2) endSession abgesichert: BffSessionService.java:403-412 — load jetzt guarded (idToken dann null), invalidate() in try/catch IllegalStateException, kein Doppel-Invalidieren/500. Test endSessionOfAnAlreadyInvalidatedSessionDoesNotFail grün. Logout-Pfad (SessionController.java:51,68) nutzt genau diese beiden Methoden.
3) Filter abgesichert: BffSessionFilter.java:32-39 prüft isInvalidated vor load/ensureFresh und returnt 401 ohne filterChain.doFilter — kein Weiterlaufen mit dem per SecurityConfig.java:93-94 (nach SecurityContextHolderFilter) bereits geladenen SecurityContext. Test invalidatedSessionIsRejectedWithUnauthorizedAndNotServed prüft Status 401 und continued=false, grün.
4) isInvalidated korrekt: BffSessionService.java:94-104 — dieselbe IllegalStateException-Erkennung wie load (Servlet-Vertrag: Attribute einer invalidierten Session werfen IllegalStateException); null-Session liefert false. Konsistent zu load, kein Fehlalarm bei gültiger Session ohne BFF-Attribut (getAttribute liefert null, kein Wurf).
5) Nachweise vollständig: eigener Lauf ./mvnw -pl frontend test im Worktree → Tests run: 158, Failures: 0, Errors: 0, BUILD SUCCESS (BffSessionServiceTest 26, BffSessionWebTest 7). Keine neuen TODOs im Diff 1d0c30c..HEAD. loadOrGone rückstandslos durch das guarded load ersetzt (grep: keine Treffer), ensureFresh profitiert an beiden load-Stellen (Z.115,168) mit.
6) Dokumentation: CHANGELOG.md-Eintrag zu TASK-77 liegt im Worktree vor, noch uncommitted — Commit durch das Doku-Gate vor dem Merge, kein Judge-Mangel.

Hinweis (kein Mangel gegen den Tasksumfang 'already invalidated', für Devil/Review): TOCTOU-Fenster bleibt, wenn die Invalidierung exakt zwischen isInvalidated (BffSessionFilter.java:32) und doFilter (Z.49) bzw. zwischen load (Z.40) und ensureFresh eintritt — load liefert dann null bzw. ensureFresh ABSENT und die Chain läuft weiter. Für den im Task benannten Fall (bereits invalidiert beim Filtereintritt) ist der Schutz deterministisch.

Votum: pass
---

author: orchestrator
created: 2026-12-15 22:08
---
Judge: PASS. Review (paladin): PASS with F1-F4 filed as TASK-88/89. Docs: CHANGELOG. PR 54 needed a merge of main and a Veracode-CDN retry; merged via PR 54, commit 3e58f06.
---
<!-- COMMENTS:END -->
