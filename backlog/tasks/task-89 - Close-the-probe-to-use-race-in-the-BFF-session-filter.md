---
id: TASK-89
title: Close the probe-to-use race in the BFF session filter
status: Done
assignee: []
created_date: '2026-12-15 21:44'
updated_date: '2026-12-17 16:23'
labels:
  - bug
  - m4
  - auth
dependencies: []
type: bug
ordinal: 204000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F1-F3 of TASK-77: isInvalidated is a non-atomic probe outside the session lock; if the session is invalidated between probe and use, load returns null, the filter treats it as 'no session' and continues with the already loaded SecurityContext (or 500 from CsrfFilter). load cannot distinguish absent from invalidated. Fix: distinguish INVALIDATED from ABSENT (result enum), re-check after use or under the session lock; validate with a mock session that answers normally on the first getAttribute and throws IllegalStateException on the second, expect 401 and no chain call. Note: the TASK-77 CHANGELOG wording 'invalidates twice' is imprecise.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 An invalidated session is distinguished from an absent one (result enum or equivalent), and the filter answers 401 without continuing the chain or hitting the CsrfFilter.
- [x] #2 A web test proves it: a mock session answers on the first attribute read and throws IllegalStateException on the second; the response is 401 and no controller/chain call is recorded.
- [x] #3 Existing BFF filter/session tests stay green.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 10:50
---
Judge-Votum TASK-89: CONDITIONAL PASS (AC #1-#3 erfuellt; Auflage J-A1 fuer Documentation-Gate/Merge)

Geprueft an HEAD 83a955b (b6b5e0a Role prover, 83a955b Role smith, beide Task: TASK-89) gegen origin/main. Diff nur BffSessionFilter.java + BffSessionFilterProbeRaceTest.java (git diff --stat origin/main..HEAD: 2 files, 78+/12-).

AC #1 PASS: Unterscheidung INVALIDATED/ABSENT als Aequivalent zum Result-Enum: Der Filter laedt zuerst (frontend/.../session/BffSessionFilter.java:32); nur bei load==null entscheidet isInvalidated (Z.33) und antwortet 401 mit return vor der Chain (Z.38-39, Chain erst Z.55). load faengt IllegalStateException als null (BffSessionService.java:82-86), isInvalidated meldet sie (Z.94-104) - invalide vs. nur abwesendes Attribut (kein Wurf -> false -> Chain) sind getrennt. CsrfFilter-500: Der Filter ist nach SecurityContextHolderFilter registriert und laeuft damit vor dem CsrfFilter (config/SecurityConfig.java:93-94); das fruehe return erreicht den CsrfFilter nicht. Zweites Fenster load-ok -> ensureFresh abgedeckt: ensureFresh laedt unter dem Session-Lock erneut nach, null -> ABSENT (BffSessionService.java:114-118), Filter antwortet bei ABSENT/DESTROYED mit 401 (BffSessionFilter.java:43-52).

AC #2 PASS, Test nicht vakuum: Mock antwortet beim 1. getAttribute, wirft ab dem 2. IllegalStateException (BffSessionFilterProbeRaceTest.java:38-40); Assertions 401 (Z.57-59) und Chain nicht fortgesetzt (Z.60-62). Eigene Gegenprobe: origin/main-Archiv plus nur die neue Testdatei -> "[an invalidated session must end the request with 401] expected: 401 but was: 200", Tests run: 1, Failures: 1, Exit 1. Auf HEAD einzelner Test Exit 0 (Tests run: 1, Failures: 0). Pfadabdeckung: Der neue Test trifft load-ok -> ensureFresh-ABSENT, der load-null/isInvalidated-Zweig (BffSessionFilter.java:33) ist durch den Bestandstest invalidatedSessionIsRejectedWithUnauthorizedAndNotServed (BffSessionWebTest.java:115-145) abgedeckt.

AC #3 PASS, Semantik erhalten: ./mvnw -o -pl frontend test selbst gelaufen -> Tests run: 173, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS, Exit 0. BffSessionService ist nicht im Diff; der else-Zweig ACTIVE/REFRESHED -> Chain (BffSessionFilter.java:41-53) bleibt unveraendert, DESTROYED/ABSENT -> 401 weiterhin (vgl. BffSessionFilterWebTest.java:73-87, BffSessionWebTest.java:100-112). Keine TODOs in den geaenderten Dateien.

Auflage J-A1 (Documentation-Gate, vor Merge): In HEAD fehlt der CHANGELOG-Eintrag zu TASK-89, und der TASK-77-Wortlaut "invalidates twice" (CHANGELOG.md:196) ist laut Task-Beschreibung unpraezise. Waehrend der Pruefung entstand eine uncommittete CHANGELOG-Aenderung im Worktree (Wortlaut-Korrektur + TASK-89-Eintrag), nicht Teil von 83a955b. Das Documentation-Gate muss sie als eigenen Commit mit Role-Trailer uebernehmen, nicht verwerfen.
---

author: orchestrator
created: 2026-12-17 16:23
---
Judge: CONDITIONAL PASS (J-A1 changelog committed). Review: PASS (F5/F6 filed as TASK-103). Merged via PR 69, commit 7c441a8.
---
<!-- COMMENTS:END -->
