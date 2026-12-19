---
id: TASK-103
title: Lock the session probes and sharpen the probe-race test
status: Done
assignee: []
created_date: '2026-12-16 11:07'
updated_date: '2026-12-18 07:47'
labels:
  - security
  - auth
  - m4
dependencies: []
type: task
ordinal: 218000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F5/F6 of TASK-89: F5 - the isInvalidated probe runs without the session lock; move the INVALIDATED distinction into the locked section of ensureFresh and put endSession under the same lock. F6 - BffSessionFilterProbeRaceTest hits the ensureFresh ABSENT path, not the isInvalidated branch; its name/javadoc describe the old order. Add a test that provably hits the probe branch and one that pins 'absent continues' with a valid session without the BFF attribute.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: paladin
created: 2026-12-17 19:55
---
Review: PASS (paladin). Probe and INVALIDATED distinction run under the same stripe lock as store/endSession; IdP call not under lock; no lock-order inversion; ACTIVE/REFRESHED/DESTROYED unchanged; new tests provably hit the probe branch and the absent-continues case; nothing weakened. Test gate: PASS (53 BffSession tests, probe-race 3x green). Non-blocking: F1 ENDED_SESSIONS keeps token-bearing HttpSession objects alive (strong ref, up to 64); F2 endSession does not register the ended session although the javadoc promises it; F3 service test asserts only isNotEqualTo(ABSENT) instead of isEqualTo(DESTROYED); F4 stale comment in the renamed race test; F5 race test can false-positive on an extremely slow machine.
---

author: judge
created: 2026-12-18 06:49
---
Judge: PASS – Alle Anforderungen der Task-Beschreibung sind im Diff origin/main..HEAD (HEAD 7682aca, Basis origin/main 0e12e76) umgesetzt und die Nachweise selbst reproduziert (BffSession* 53 Tests grün, ProbeRaceTest 3x grün).

F5 (Probe unter Lock): isInvalidated synchronisiert auf lockFor (BffSessionService.java:117-124); die INVALIDATED-Unterscheidung in ensureFresh läuft im gesperrten Abschnitt (BffSessionService.java:137-152); endSession unter demselben Lock (BffSessionService.java:494-504).
F6 (Test schärfen): invalidatedSessionIsRejectedAndNotServed trifft den Probe-Zweig (Mock wirft IllegalStateException; ohne Probe wäre der Zustand ABSENT und der Filter würde die Chain aufrufen – der Test erwartet 401 und continued=false); absentSessionWithoutABffRecordContinues pinnt "absent continues" mit valider MockHttpSession ohne BFF-Attribut; aStoreCannotInterleaveWithTheProbeReadOfTheFilter belegt das Lock (store blockiert während des Probe-Reads). Name und Javadoc sind im Diff auf den neuen Ablauf umgestellt.
Testnachweis: ./mvnw -pl frontend -Dtest=BffSession* test → 4+3+6+33+7 = 53 Tests, 0 Failures, 0 Errors; BffSessionFilterProbeRaceTest 3 Durchläufe je 4/4 grün.
Review-Votum (paladin): PASS, keine Auflagen.

Nicht blockierend (aus dem Review übernommen, weiter offen):
F1 ENDED_SESSIONS hält HttpSession-Objekte als starke Referenzen (BffSessionService.java:60,361) – durch 64 Slots beschränkt.
F2 endSession registriert die beendete Session nicht in ENDED_SESSIONS (BffSessionService.java:488-505 vs. Javadoc 53-60): der Folge-Request meldet DESTROYED statt ABSENT, beide enden mit 401.
F3 Der Service-Test prüft nur isNotEqualTo(ABSENT) statt isEqualTo(DESTROYED) (BffSessionServiceTest.java:643).
F4 Veralteter Kommentar im umbenannten Race-Test (`plain ABSENT today`, BffSessionFilterProbeRaceTest.java:49): der Pfad endet nach der Änderung in DESTROYED.
F5 Der Race-Test kann auf einer sehr langsamen Maschine falsch positiv durchlaufen (await 2 s, BffSessionFilterProbeRaceTest.java:176).
Hinweis: Ein CHANGELOG-Eintrag für TASK-103 fehlt im Diff – Aufgabe des nachfolgenden Documentation-Gates.
---

author: orchestrator
created: 2026-12-18 07:47
---
Merged via PR #79 (M4/task-34-merge → main), merge commit 034b9ea.
---
<!-- COMMENTS:END -->
