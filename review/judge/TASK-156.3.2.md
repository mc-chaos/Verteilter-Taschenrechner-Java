# Judge-Votum TASK-156.3.2

Walking skeleton: backend SOAP service with H2 persistence and Artemis reply

- **Task-ID:** `TASK-156.3.2`
- **Gate:** `judge`
- **Prüfer:** `judge` (Rolle `judge`)
- **Datum:** `2026-12-28`
- **Geprüfter Stand:** Worktree `worktrees/M7/task-156.3.2-backend-soap`,
  Branch `M7/task-156.3-backend-soap` (HEAD `90e69a5`) plus 11 geänderte
  und 16 neue, noch nicht committete Dateien.
- **Votum:** `fail-mit-Auflagen` (bedingtes PASS: AC1–AC4 erfüllt, AC5 nur
  zur Hälfte — Tests grün, PR/Merge/Sync steht noch aus; Auflage 1).

## Eigener Nachweis

- Eigener Lauf im Worktree:
  `./mvnw -B -ntp verify` → Exit 0, `BUILD SUCCESS`
  (`/tmp/opencode/judge-156.3.2-verify.log:528`), contract 33 Tests
  (`:53`), backend 48 Tests (`:436`), frontend 5 Tests (`:511`), jeweils
  `Failures: 0, Errors: 0, Skipped: 0`. Deckt sich mit
  `/tmp/opencode/task-156.3.2-final-verify.log:528`.
- Red-Belege vorhanden: `/tmp/opencode/task-156.3.2-red.log`
  (Kompilierfehler der neuen Contract-Tests vor der Implementierung) und
  `/tmp/opencode/task-156.3.2-red2.log` (6 Failures/2 Errors vor den
  Review-Fixes).
- Doku-Prüfung: `scripts/check-docs.sh --strict` →
  `/tmp/opencode/task-156.3.2-check-docs.log` meldet
  `OK all checked links (564) and anchors valid`;
  `/tmp/opencode/task-156.3.2-markdownlint.log` ist leer (Exit 0).
- Keine neuen `TODO`/`FIXME`/`XXX`-Kommentare ohne Task:
  `grep -rn "TODO\|FIXME\|XXX" backend/src contract/src
  docs/architecture.md docs/observability.md CHANGELOG.md README.md`
  → keine Treffer.
- Dokumentation im selben Task aktualisiert (uncommitted im Worktree):
  `CHANGELOG.md` (TASK-156.3.2-Eintrag), `README.md`
  (Abschnitt "Backend walking skeleton" mit Ports und Environment-Variablen),
  `docs/architecture.md` (Slice-Beschreibung, Datenmodell, `owner` nullable
  bis M4), `docs/observability.md` (Trace-Propagation-Absatz), `codemap.md`,
  `backend/codemap.md`, `contract/codemap.md`.

## Abnahmekriterien

| # | Kriterium | Erfüllt | Beleg |
|---|-----------|---------|-------|
| 1 | Backend exponiert den One-Way-SOAP-Endpunkt `calculate` und nimmt `a`, `b`, `operator` und den `correlationId`-SOAP-Header an | ja | `CalculationEndpoint.java:57-90` (`@PayloadRoot` `calculationRequest`, `@RequestPayload CalculationRequest`, Header-Auslese `:64,92-116`), `WebServiceConfig.java:30-37` (Servlet `/ws/*` + WSDL-Bean), `calculator.wsdl:11-20,32-46` (One-Way-PortType, schema `a,b,operator`, `correlationId`-Header), `CalculatorWsdlTest.java:35-48,69-92,94-120`; Integrationstest `SoapCalculationIntegrationTest.java:105-144` (gültiger Request → HTTP 200) und `:187-199` (fehlender/leerer Header → Client-Fault) |
| 2 | Backend berechnet `add`/`sub`/`mul`/`div` nach SPECS-Regeln und persistiert jede akzeptierte Berechnung in H2 | ja | `CalculationService.java:17-46` (`BigInteger`, Operator-Allow-List `add/sub/mul/div`, Null-Operand → `INVALID_OPERAND`, Divisor-Guard → `DIVISION_BY_ZERO`, `BigInteger.divide` trunkierend, keine Längenprüfung gem. FR-34); SPECS-Abgleich: FR-2/3/4/5/6/8/34 in `docs/SPECS.md:82-87,110`; Tests `CalculationServiceTest.java:19-156` (alle Operatoren, Trunkierung `-7/2=-3`, negative Operanden, `5-5=0`, Null-Operand, Divisor-Guard, 100-stellig, 101-stellig akzeptiert, ungültige Operanden/Operatoren). Persistenz `CalculationRepository.java:21-40` (INSERT mit `status` `done`/`error`, `result`/`error_code`, `owner=null`, `created_at`/`resolved_at`), Schema `schema.sql:1-15` (FR-33), Integrationstest `SoapCalculationIntegrationTest.java:74-94` (Tabelle/Spalten auf Startup), `:105-144` (Done-Zeile), `:146-184` (Error-Zeile mit `result=null`, `error_code=INVALID_OPERAND`) |
| 3 | Backend publiziert Ergebnis- oder Fehler-Reply mit Correlation ID an die Artemis-Queue `calculator.results` | ja | `ReplyPublisher.java:21-52` (XML-`calculationResponse` in `urn:mcchaos:calculator`, `JMSCorrelationID`, boolesches Property `error`, Queue `REPLY_QUEUE = "calculator.results"` `CalculationContract.java:13,19`), 4-s-TTL `application.yml:34-36`; Integrationstest `SoapCalculationIntegrationTest.java:130-143` (Done-Reply, XML-Felder, TTL-Fenster), `:170-183` (Error-Reply, `error=true`, `errorCode`), `:290-298` (JMS-Expiration ~4000 ms); Unit-Test `ReplyPublisherTest.java:43-92`; Persistenz vor Publish `CalculationEndpoint.java:78-86` mit Test `:202-217` (kein Reply bei Server-Fault) |
| 4 | Backend propagiert W3C-Trace-Kontext und trägt die Correlation ID in seinen Spans | ja | `CalculationEndpoint.java:69-89` (Parent-Kontext aus `traceparent`/`tracestate`, Span `calculate`, Attribut `correlationId`), `:118-155` (W3C-Parsing inkl. `TraceState`, ungültige Werte ignoriert), Publish innerhalb des Spans `:77-86`; Integrationstest `TracePropagationIntegrationTest.java:103-129` (gleiche Trace-ID, neuer Span als Kind des Incoming-Spans, `TraceState`-Eintrag `vendor=value`, Attribut `correlationId`, Reply-Publish im selben Trace/Span) |
| 5 | Unit- und Integrationstests grün und PR mit `main` gemerged, Sync `0 0` | teilweise | Tests grün: eigener `./mvnw -B -ntp verify` Lauf oben (33/48/5, 0 Fehler). **Nicht erfüllt/offen:** die Änderungen sind im Worktree uncommittet (`git status --short`: 11 geänderte, 16 neue Dateien), Branch/PR nicht vorhanden, damit weder PR-Merge noch `git rev-list --left-right --count origin/main...main` = `0 0` belegt. Prozessschritt nach Judge/Review/Doku, kein Code-Mangel (Auflage 1). |

## Befunde

Keine offenen Code-, Test- oder Doku-Mängel zu AC1–AC4 gefunden.

- **F1 (Review, geschlossen):** 1-MB-Grenze und XXE-Guards sind vorhanden
  und getestet — `WebServiceConfig.java:22-28` (`setMaxMessageSize(1 MB)`),
  `WebServiceConfigMessageFactoryTest.java:56-163` (Größengrenze,
  External General/Parameter Entity, XInclude, Kontrollfall), grün im
  eigenen Verify-Lauf (`judge-156.3.2-verify.log:210`, 5 Tests).
- **F2 (Review, geschlossen):** Client-/Server-Fault unterscheidbar ohne
  Internals — `GenericFaultResolver.java:22-35`
  (`addClientOrSenderFault` vs. `addServerOrReceiverFault`),
  `SoapCalculationIntegrationTest.java:187-255` prüft beide Pfade
  (`faultcode` Client bzw. Server, keine Stacktrace-Pfade, keine
  Writes/Replies).
- **F3 (Review, geschlossen):** FR-34, keine Längenvalidierung im Backend —
  `CalculationService.java:17-46` prüft nur `-?[0-9]+`, kein Längenlimit;
  `CalculationServiceTest.java:104-116` weist 101-stelligen Operanden als
  gültig aus.
- **F4–F11 (Review-Follow-ups/Deferrals):** keine Abnahmekriterien dieses
  Tasks; als Follow-up geführt, hier nicht als Mangel gewertet.

## Hinweis (keine Auflage)

Die Task-Beschreibung nennt neben den ACs „provides a container image“.
Die Abnahmekriterien AC1–AC5 fordern kein Container-Image, und im Worktree
liegt kein `Containerfile`/`Dockerfile` (das ist Thema der Folge-Task
TASK-156.3.5, Compose-Stack). Nicht als Mangel dieses Tasks gewertet.

## Auflagen

- [ ] **A1 (zu AC5):** PR ist mit grünen Checks gemerged und `main` ist mit
  `origin/main` synchron (`git rev-list --left-right --count origin/main...main`
  druckt `0 0`); danach AC5 in der Task-Datei abhaken. Erfüllt, wenn
  Merge-Commit/PR-Nummer belegt ist und der Sync-Befehl `0 0` zeigt.

## Merge-Empfehlung

`merge after conditions` — inhaltlich sind AC1–AC4 vollständig belegt und
alle früheren Gate-Bedingungen geschlossen; vor dem Schließen von AC5
müssen Commit, PR-Merge und Sync `0 0` vollzogen werden.
