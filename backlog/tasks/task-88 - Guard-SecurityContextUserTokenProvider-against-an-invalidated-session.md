---
id: TASK-88
title: Guard SecurityContextUserTokenProvider against an invalidated session
status: Done
assignee: []
created_date: '2026-12-15 21:44'
updated_date: '2026-12-16 10:35'
labels:
  - bug
  - m4
  - auth
dependencies: []
type: bug
ordinal: 203000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Review F4 of TASK-77: SecurityContextUserTokenProvider (frontend soap) reads httpSession.getAttribute without catching IllegalStateException, so the same invalidation race ends in 500 instead of a clean error. No data gain, but the same error class TASK-77 addresses.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 An invalidated HTTP session is handled cleanly by SecurityContextUserTokenProvider (no uncaught IllegalStateException, no 500): the documented fallback semantics apply.
- [x] #2 A regression test proves it (session invalidated between load and getAttribute).
- [x] #3 Existing frontend tests stay green.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 10:22
---
Judge-Votum: PASS (keine Auflagen)

Geprüfter Stand: Branch M4/task-88-token-provider, Commits ffd0cf1 (Role: prover) und 0160479 (Role: smith) über origin/main, Diff nur SecurityContextUserTokenProvider.java + SecurityContextUserTokenProviderTest.java. Eigene Läufe im Worktree (nicht nur Behauptung der Lanes):
- ./mvnw -o -pl frontend -Dtest=SecurityContextUserTokenProviderTest test -> Tests run: 3, Failures: 0, Errors: 0, Exit 0
- ./mvnw -o -pl frontend test -> Tests run: 172, Failures: 0, Errors: 0, Exit 0

AC #1 (invalidierte Session sauber behandelt, kein 500, dokumentierte Fallback-Semantik): ERFÜLLT. SecurityContextUserTokenProvider.java:47-56 fängt IllegalStateException um getAttribute (Z.48) und gibt null zurück; currentUserToken wirft dann die dokumentierte TokenExchangeException (Z.39; Vertrag UserTokenProvider.java:15). Konsistent mit BffSessionService.load (BffSessionService.java:75-86: ISE -> null = abwesend, Kommentar Z.83-85). Kein 500 im Aufrufpfad: CalculationController.java:79-83 fängt RuntimeException (TokenExchangeException ist RuntimeException, TokenExchangeException.java:9), räumt auf (disarm/remove) und antwortet 503 SERVICE_UNAVAILABLE. Kein Fallback auf Service-Token: Rückgabe null führt zwingend in die TokenExchangeException.

AC #2 (Regressionstest, nicht vakuum): ERFÜLLT. SecurityContextUserTokenProviderTest.java:59-75: Mock-HttpSession wirft auf getAttribute(SESSION_ATTRIBUTE) genau die IllegalStateException, die ein Container nach Invalidierung wirft (Z.65-66); Request über MockHttpServletRequest + RequestContextHolder verdrahtet (Z.67-69); Assertion verlangt TokenExchangeException mit exakter Message (Z.71-74). Vor dem Fix lief dieselbe Zeile ungeguarded, der Test musste mit ISE statt TokenExchangeException rot sein (deckt sich mit dem belegten Rot vor dem Fix). Mock statt MockHttpSession ist im Test begründet (Z.60-63: getSession(false) würde eine echte invalidierte MockSession verwerfen) und trifft exakt das Race-Fenster zwischen getSession(false) (Provider Z.45) und getAttribute (Z.48). Semantik im Javadoc Z.46-57 dokumentiert und aus BffSessionService.load abgeleitet.

AC #3 (bestehende Frontend-Tests grün): ERFÜLLT durch Eigenlauf oben: 172/172, Exit 0.

Übrige Judge-Schritte: Keine TODO/FIXME im Diff (grep ohne Treffer). Keine offenen Auflagen aus vorherigen Gates im Task sichtbar. Keine Dateien durch den Judge geändert.

Hinweis N1 (keine Auflage, kein Mangel der geprüften Commits): Während meiner Testläufe erschien parallel eine uncommittete Änderung an CHANGELOG.md im Worktree (Zeitstempel 2026-12-16 11:21:39, Inhalt passend zu TASK-88). Sie ist nicht Teil von ffd0cf1/0160479 und wurde vom Judge nicht berührt; Commit gehört in den nachgelagerten Documentation-Schritt.
---

author: orchestrator
created: 2026-12-16 10:35
---
Judge: PASS. Review: PASS (F1/F2 fixed). Merged via PR 68, commit ccc2ebe.
---
<!-- COMMENTS:END -->
