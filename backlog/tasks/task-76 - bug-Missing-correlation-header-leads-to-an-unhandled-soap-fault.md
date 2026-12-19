---
id: TASK-76
title: '[bug] Missing correlation header leads to an unhandled soap fault'
status: Done
assignee: []
created_date: '2026-12-15 15:05'
updated_date: '2026-12-16 00:41'
labels:
  - bug
  - m4
  - soap
dependencies: []
ordinal: 191000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Context: M4/TASK-34.7. In CalculationEndpoint.java (lines 89 and 109-122) a missing correlation header leads to an unhandled SOAP fault.
<!-- SECTION:DESCRIPTION:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: judge
created: 2026-12-16 00:15
---
Judge-Gate TASK-76 (Worktree worktrees/M4/task-76-correlation, Commits 2de32d2 smith, de6c043 prover; CHANGELOG uncommitted): Votum fail-mit-Auflagen (CONDITIONAL).

Vorbemerkung: TASK-76 hat keine AC/DoD (backlog task view TASK-76: No acceptance criteria/DoD defined). Geprüft gegen die Task-Beschreibung plus docs/SPECS.md FR-10 (SOAP-Fehler nur generationsunabhängige generische Codes, keine Internas/Stacktraces) und FR-39 (SOAP-Faults nur für Protokollfehler vor Annahme). Keine früheren Gate-Kommentare in TASK-76 (comments: []).

Erfüllt (mit Belegen):
1. Interpretation Ablehnung statt Fallback-ID ist tragfähig: Die Antwort wird per Correlation-ID aus dem SOAP-Header geroutet (CalculationEndpoint.java:38-40); FR-13/FR-32 (docs/SPECS.md:89/108) sehen die vom Frontend erzeugte UUID im Header vor, die asynchrone Antwort wird per JMS-Selektor auf diese ID gewählt (FR-17): eine serverseitig erfundene Fallback-ID könnte der wartende Frontend-Aufruf nie zuordnen. Ablehnung vor Persistenz/Publish: Wurf in CalculationEndpoint.java:89 vor handle() (:109-122); Test belegt verifyNoInteractions(repository, replyPublisher) in CalculationEndpointTest.java:131.
2. Meldung ohne Interna im annotierten Pfad: Fault-String und Exception-Message sind identisch und sicher (MissingCorrelationIdException.java:14-19); Test prüft contains correlation und not Exception/at io.github (:126-130), FR-10 inhaltlich erfüllt.
3. Alt-Tests legitim angepasst, Intention erhalten: ownerComesFromTheValidatedTokenSubject (:75-78), requestInputCannotSetTheOwner (:86-88) und errorCalculationIsStoredBeforeTheErrorReply (:97-101) übergeben jetzt einen echten Correlation-Header statt null und prüfen dessen Durchreichung (eq CORRELATION_ID statt isNull); Kernabsichten (Owner aus Token, gefälschter Owner wirkungslos, Error vor Reply persistieren) unverändert.
4. Eigener Testlauf: ./mvnw -pl backend test ergibt Tests run: 71, Failures: 0, Errors: 0, BUILD SUCCESS (Exit 0); CalculationEndpointTest 4/4 grün.
5. Doku/CHANGELOG-Eintrag im Worktree vorhanden (uncommitted, Doku-Gate); kein neues TODO im Diff (git diff HEAD~2..HEAD ohne Treffer).

Mangel:
F1 Client-Fault in der produktiven Dispatcher-Kette nicht nachgewiesen, nach Default-Kette Server-Fault zu erwarten. Der Test instanziiert den Resolver von Hand (CalculationEndpointTest.java:118-119: new SoapFaultAnnotationExceptionResolver()) und umgeht damit die reale Kette. In backend/src/main gibt es weder einen EndpointExceptionResolver-Bean noch eine WsConfigurer-Resolverkonfiguration (grep ohne Treffer); WebServiceConfig.java:18-23 registriert nur das MessageDispatcherServlet. Die ausgelieferte Default-Strategie (spring-ws-core 5.1.0, über spring-boot-starter-web-services backend/pom.xml:36: SoapMessageDispatcher.properties) listet SimpleSoapExceptionResolver vor SoapFaultAnnotationExceptionResolver; beide haben Order LOWEST_PRECEDENCE (javap AbstractEndpointExceptionResolver: 2147483647), die DefaultStrategiesHelper-Sortierung ist stabil, und SimpleSoapExceptionResolver erzeugt unbedingt einen Server/Receiver-Fault mit der Exception-Message (javap). Damit trifft produktiv zuerst der Simple-Resolver: definierter Fault mit sicherer Meldung (dank MissingCorrelationIdException.java:19), aber Server- statt Client-Fault -- die Behauptung Client-Fault in Testname (:106) und CHANGELOG ist so nicht gedeckt. FR-39/Protokollsemantik (fehlender Header ist Client-/Protokollfehler vor Annahme) verlangt den Client-Fault.

F2 Nachweis für leeren Header fehlt: Code lehnt blanken Header-Text mit ab (CalculationEndpoint.java:170-175), getestet ist nur header==null (CalculationEndpointTest.java:114-116). CHANGELOG behauptet den Leerfall mit.

Auflagen (einzeln prüfbar):
A1: SoapFaultAnnotationExceptionResolver als Bean mit Vorrang vor SimpleSoapExceptionResolver registrieren (oder gleichwertige Dispatcher-Konfiguration), sodass @SoapFault(FaultCode.CLIENT) produktiv greift. Nachweis: Integrationstest durch die echte Dispatcher-Kette (SOAP-Request ohne Correlation-Header, gültige Authentifizierung) mit Assertion auf Client-Faultcode, Faultstring The correlation header is missing or empty, und verifyNoInteractions(repository, replyPublisher); bestehender Test bleibt oder wird auf diese Kette umgestellt. Erst danach gilt die CHANGELOG-Aussage FaultCode.CLIENT als belegt.
A2: Testfall für Header mit leerem/blankem Text ergänzen (gleiche Ablehnung wie bei fehlendem Header), grün.

Keine Code-/Teständerung durch den Judge; nur gelesen und Tests ausgeführt.
---

author: orchestrator
created: 2026-12-16 00:41
---
Judge: CONDITIONAL (A1 resolver precedence, A2 blank header) then CONFIRMED; review (paladin): PASS, F1 id validation fixed, F2 open, R1 test uses a manual dispatcher, R3 UUID strictness is a documented widening. Docs: CHANGELOG. Merged via PR 57, commit 3b58eb7.
---
<!-- COMMENTS:END -->
