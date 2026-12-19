---
id: TASK-70
title: '[task] Close the M4 test gaps from the devil gate'
status: Done
assignee: []
created_date: '2026-12-15 15:04'
updated_date: '2026-12-16 06:07'
labels:
  - task
  - m4
  - testing
dependencies: []
ordinal: 185000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. Missing coverage for session rotation, nginx blocking of IdP admin paths, and mTLS negative cases.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Session rotation: A refresh adopts the rotated refresh token so the old one is never reused, and a refresh result is discarded when a new login replaced the session.
- [x] #2 The HTTP session id changes on a successful login while the BFF session survives in the rotated session.
- [x] #3 nginx blocks the IdP admin paths from outside while the OIDC login paths stay reachable.
- [x] #4 mTLS negative cases: a missing or foreign client certificate fails the handshake, an invalid service token is rejected, and a valid certificate/token is accepted as positive control.
- [x] #5 All added tests run green in the validator run (frontend suite, bats, mtls_negative).
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 05:36
---
Judge-Gate TASK-70: CONDITIONAL (fail-mit-Auflagen)
Geprüft: Commit 915c537 auf M4/task-70-test-gaps (1 Commit über origin/main, 6 Dateien, git diff origin/main..HEAD). In TASK-70 lagen vorher keine Gate-Voten vor; der Devil-Gate-Ursprung ist der Task selbst (Context M4/TASK-34.7).

AC1 Session rotation — teilweise belegt:
- Erfüllt für den Adoptions-Teil: BffSessionServiceTest.java:106 refreshAdoptsTheRotatedRefreshTokenSoTheOldOneIsNeverReused laesst zwei Refreshes nacheinander laufen und assertiert presented == [refresh-1, refresh-2] (Zeile 140). Wuerde applyRefresh das rotierte Token nicht uebernehmen, praesentierte der zweite Refresh das alte refresh-1 — der Test unterscheidet die Faelle also wirklich (Produktions-Guard: BffSessionService.java:164-201, Re-Read nach dem IdP-Call).
- Discard-Teil nur teilweise: refreshResultIsDiscardedWhenANewLoginReplacedTheSession (BffSessionServiceTest.java:144) ersetzt die Session waehrend des IdP-Calls durch subject user-2 mit refresh-new und assertiert State.ACTIVE, unveraenderte Replacement-Tokens, kein invalidate. isSameSession (BffSessionService.java:213-217) prueft aber Subject UND Refresh-Credential; der Test aendert beide Bedingungen zugleich (siehe J2).

AC2 HTTP-Session-ID wechselt beim Login — erfüllt:
OidcLoginIssuerTest.java:159 successfulLoginRotatesTheHttpSessionId durchlaeuft den echten MockMvc-Login (code+state, requestedSessionId als gueltig markiert, mit Begruendung im Testkommentar) und assertiert: neue Session-ID ungleich der vor dem Login, BFF-Session-Attribut in der rotierten Session vorhanden, Redirect auf /. Surefire/Validator: OidcLoginIssuerTest Tests run: 4 (vorher 3), mein Eigenlauf (s. AC5) bestaetigt 4/4 gruen.

AC3 nginx blockiert IdP-Admin-Pfade, OIDC-Pfade offen — erfüllt:
tests/unit/nginx-idp-paths.bats startet die echte services/webui/nginx.conf im WebUI-Image (Scratch-Kopie aendert nur Listen-Port 8443->9443 und pid-Pfad) und probt 25 Pfade: 10 erlaubte OIDC-/UI-Pfade muessen 502 (proxied, Upstream unten) liefern — deckungsgleich mit nginx.conf:127-165; 13 Admin-Pfade inkl. Subpfad /auth/v1/users/someone muessen 403 liefern — deckungsgleich mit nginx.conf:168-203; /auth/v1/admin und /auth/v1/not-exposed muessen 404 liefern (Catch-all nginx.conf:206-208). Validator-Log 03: ok 1; mein Eigenlauf: bats 1..1 ok 1, Exit 0.

AC4 mTLS-Negativfaelle — erfüllt:
tests/security/mtls_negative.sh: MTLS-1 Positivkontrolle (gueltiges WebUI-Zertifikat, GET /api/csrf = 200); MTLS-2 fehlendes Zertifikat -> curl-Exit ungleich 0 (Handshake-Fehler); MTLS-3 selbstsigniertes Fremdzertifikat -> curl-Exit ungleich 0; MTLS-4/5 Operator-Service ohne/mit ungueltigem Bearer-Token ueber gueltiger mTLS-Verbindung = 401; MTLS-6 Frontend mit ungueltigem Token = 401. Verifizierung wird nie abgeschaltet (--cacert auf die step-ca-Root gepinnt, kein -k); Skip ergibt Exit 2, sodass ein gruener Lauf nicht leer sein kann. Eingebunden in tests/security/run.sh. Validator-Log 04: 6 PASS-Zeilen, passed=6 failed=0 skipped=0.
Hinweis (keine Auflage): Handshake-Negativfaelle laufen gegen den Frontend-Einstiegspunkt; die Token-Negativfaelle belegen fuer Operator und Frontend, dass eine Verbindung mit gueltigem Zertifikat die TLS-Schicht passiert (HTTP-401 statt Handshake-Fehler). Ein Valid-Token-200-Gegencheck fuer den Operator steht in dieser Suite nicht, existiert aber in der Bestandssuite api_token_checks.

AC5 Alle Tests grün im Validator-Lauf — erfüllt:
Validator-Logs /tmp/opencode/validator-task70/: 01/02 Frontend OidcLoginIssuerTest Tests run: 4, BffSessionServiceTest Tests run: 28, gesamt Tests run: 167, Failures: 0, BUILD SUCCESS; 03 bats ok 1; 04 mTLS 6/6. Meine unabhaengigen Reproduktionen im Worktree: ./mvnw -o -pl frontend test -Dtest=BffSessionServiceTest,OidcLoginIssuerTest -> Tests run: 32, Failures: 0, BUILD SUCCESS, Exit 0; bats tests/unit/nginx-idp-paths.bats -> ok 1, Exit 0. (mTLS-Eigenrerun unterblieb: CA-Extraktion aus dem laufenden Stack per podman exec war mit Permission denied abgelehnt; der Validator-Nachweis mit je einer PASS-Zeile pro Check und skipped=0 ist vollstaendig.)

Auflagen:
J1 [vor Merge zu beheben] Worktree ist dirty: M tests/security/README.md. Die uncommittete Aenderung korrigiert exakt zwei Stellen, die im Commit 915c537 falsch sind — HEAD:tests/security/README.md:19 behauptet run.sh laeufe mit beiden Suites (jetzt drei, mtls_negative.sh kam hinzu) und die Einleitung nennt die MTLS-Faelle nicht. Auflage: die README-Korrektur committen (oder gleichwertig), sodass git status im Worktree sauber ist; pruefbar ueber git show HEAD:tests/security/README.md.
J2 [Low] Discard-Test isoliert die Guard-Bedingungen nicht (s. AC1): Replacement mit anderem Subject UND anderem Refresh-Token. Der realistische Fall Neu-Login desselben Users (gleiches Subject, neues Refresh-Token) ist unbewiesen; eine Mutation, die eine der beiden Bedingungen in isSameSession (BffSessionService.java:213-217) entfernt, bliebe gruen. Auflage: Variante mit gleichem Subject und abweichendem Refresh-Token ergaenzen, Discard-Assertions wie im Bestandstest; pruefbar im Testcode und im gruenen Lauf.

Sonstiges: keine neuen TODO/FIXME-Kommentare im Diff (grep ohne Treffer). Dokumentation im Task aktualisiert (tests/security/README.md MTLS-Abschnitt), bis auf J1.
---

author: judge
created: 2026-12-16 05:56
---
Judge-Gate TASK-70 Delta-Pruefung zu Kommentar #1 (CONDITIONAL): PASS
Geprueft: git diff 915c537..d323ce6 (Commit d323ce6, 5 Dateien) im Worktree M4/task-70-test-gaps; git status sauber (keine Ausgabe). Dieses Votum ersetzt das CONDITIONAL aus Kommentar #1; J1 und J2 sind geschlossen, keine neuen Auflagen.

J1 (README committet) — geschlossen:
Worktree ist sauber. git show HEAD:tests/security/README.md:7 nennt MTLS-1 bis MTLS-8, Zeile 19: run.sh runs all three suites. Die in #1 beanstandete falsche both-suites-Aussage ist im Commit korrigiert.

J2 (gleiches Subjekt, neues Refresh-Token) — geschlossen:
Neuer Test refreshResultIsDiscardedWhenTheSameUserSignedInAgain, BffSessionServiceTest.java:174. Die Replacement-Session hat subject user-1 (Zeile 184) — identisch zum Subjekt der Ausgangs-Session (session() Zeile 43) — und unterscheidet sich nur im Refresh-Token (refresh-new statt refresh-1). Assertions wie im Bestandstest: State.ACTIVE, stored ist dieselbe Replacement-Instanz, accessToken/refreshToken unveraendert, kein invalidate. Damit ist die Credential-Bedingung in isSameSession (BffSessionService.java:213-217) isoliert: wuerde man sie entfernen, liefe applyRefresh auf die Replacement-Session, der State waere REFRESHED statt ACTIVE und die Token-Assertions braechen um. (Die Mutationsprobe liegt als Artefakt nicht vor — /tmp/opencode/task70-mutation-1 stammt von vor diesem Test und enthaelt kein Log; der logische Beleg oben ersetzt ihn, keine Auflage.)
Zaehler: BffSessionServiceTest 28 -> 29 Tests (Validator-Log /tmp/opencode/task-70-test-gate/01-mvnw-frontend-test.log:185 Tests run: 29; mein Eigenlauf s.u.).

F1 (MTLS-7/8 Token-Positivkontrolle) — geschlossen:
mtls_negative.sh holt ein echtes Operator-Token per client_credentials vom IdP (Zeile 139, --cacert gepinnt), bildet das manipulierte Token als valid+x, streamt beide mit umask 077 in den WebUI-Container (Zeilen 148, 150; Cleanup entfernt sie per Trap). MTLS-7 assertiert 200 mit gueltigem Token (Zeile 237), MTLS-8 assertiert 401 mit der manipulierten Kopie (Zeile 239) — beide nur innerhalb von if bearer vorhanden; fehlt die Zeile im Output, faellt der Check mit leerem Status durch (fail-closed statt falsch gruen). Ohne Token expliziter SKIP mit Begruendung (Zeile 242).

F3 (run.sh Exitcode) — geschlossen:
tests/security/run.sh:11-21 run_suite worst-wins: ein spaeterer Skip (2) ueberschreibt keinen frueheren Fehler (1), ein spaeterer Fehler ueberschreibt einen frueheren Skip; danach exit rc. bash -n ohne Fehler.

F5 (Scanner-Muster entfernt, Key 0600) — geschlossen:
KEY_EXT-Konstruktion in beiden Dateien entfernt (grep ohne Treffer), literale tls.key/task70-rogue.key-Pfade; chmod 0600 in mtls_negative.sh:113 und nginx-idp-paths.bats:35; bats nutzt --user 0 (Zeile 53), damit nginx den 0600-Key lesen kann. Kommentare benennen den gitignored tmp-Pfad als Ablage-ohne-Repo.

MTLS-7/8-Skip im Validator-Lauf — akzeptabler Umgebungs-Skip, kein offener Nachweis:
Validator-Log /tmp/opencode/task-70-test-gate/03-mtls-negative.log zeigt 6 PASS (MTLS-1..6) plus eine SKIP-Zeile mit konkreter Begruendung (jq, backend.conf mit IDP_BACKEND_CLIENT_SECRET, erreichbarer IdP — in der Validator-Umgebung nicht gegeben), passed=6 failed=0 skipped=1; das Skript endet dafuer mit Exit 2, also kein falsches Gruen. Der Nachweis fuer 7/8 ist anderweitig erbracht: Prover-Lauf mit M4_BACKEND_CONF 8/8 Exit 0 (vom Orchestrator benannt) und meine unabhaengige Reproduktion:
M4_DEV_CA=.../worktrees/M4/task-34-authentication/secrets/step-ca/certs/root_ca.crt M4_BACKEND_CONF=.../worktrees/M4/task-34-authentication/secrets/idp/backend.conf bash tests/security/mtls_negative.sh
Ergebnis: 8 PASS-Zeilen inkl. MTLS-7 operator service accepts a valid service token over mTLS und MTLS-8 ... rejects the tampered copy, checks passed=8 failed=0 skipped=0, Exit 0.
AC5 (Validator-Lauf: Frontend-Suite, bats, mtls 1-6) bleibt erfuellt; MTLS-7/8 sind die Review-Erweiterung F1 und sind durch Prover- und Judge-Lauf gruen belegt.

Weitere Eigenreproduktionen im Worktree:
./mvnw -o -pl frontend test -Dtest=BffSessionServiceTest,OidcLoginIssuerTest -> OidcLoginIssuerTest Tests run: 4, BffSessionServiceTest Tests run: 29, gesamt 33, Failures: 0, BUILD SUCCESS, Exit 0 (decker mit Validator-Log 01: gesamt 168, Failures: 0).
bats tests/unit/nginx-idp-paths.bats -> 1..1, ok 1, Exit 0 (mit neuem 0600/--user-0-Setup, AC3 unveraendert).
bash -n run.sh + mtls_negative.sh ok. git status sauber.

Fazit: AC1-AC5 erfuellt, J1/J2 und F1/F3/F5 geschlossen. Votum PASS.
---

author: orchestrator
created: 2026-12-16 06:07
---
Gates: validator PASS (168 frontend tests, bats 1/1, mtls 6 pass + MTLS-7/8 env skip, 8/8 with backend secret), judge PASS (delta after J1/J2), review PASS (F1-F5 fixed, F7-F9 filed as TASK-97), docs gate (README). Merged via PR 59, commit 3e5ea63.
---
<!-- COMMENTS:END -->
