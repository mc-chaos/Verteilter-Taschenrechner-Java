# Judge-Votum TASK-156.3.3

Walking skeleton: frontend REST API with SOAP client and Artemis reply consumer

- **Task-ID:** `TASK-156.3.3`
- **Gate:** `judge`
- **Prüfer:** `judge` (Rolle `judge`)
- **Datum:** `2026-12-29`
- **Geprüfter Stand:** Worktree `worktrees/M7/task-156.3.3-frontend-rest`,
  Branch `M7/task-156.3.3-frontend-rest` (Basis `1dd76c6`) plus 11 geänderte
  und 30 neue, noch nicht committete Dateien (`git status --porcelain=v1 -uall`).
- **Votum:** `fail-mit-Auflagen` (bedingtes PASS: AC1–AC5 erfüllt; AC6
  Tests grün, Commit/PR/Merge steht noch aus — Auflage A1).

## Eigener Nachweis

- Eigener Lauf im Worktree:
  `./mvnw -B -ntp verify` → Exit 0, `BUILD SUCCESS`
  (`/tmp/opencode/judge-156.3.3-verify.log:1255`), contract 33 Tests
  (`:53`), backend 48 Tests (`:432`), frontend 70 Tests (`:1238`),
  jeweils `Failures: 0, Errors: 0, Skipped: 0`. Deckt sich mit
  `/tmp/opencode/task-156.3.3-full-verify.log:1264,1269`
  (`BUILD SUCCESS`, `MVN_EXIT=0`; 33/48/70 Tests) und
  `/tmp/opencode/task-156.3.3-fix-verify.log:800,810` (70 Frontend-Tests
  grün, `BUILD SUCCESS`).
- Red-/Regressionsbelege vorhanden:
  - `/tmp/opencode/task-156.3.3-red.log` — Kompilierfehler der neuen
    Contract-/Frontend-Tests vor der Implementierung.
  - `/tmp/opencode/task-156.3.3-red-f1.log:147-188` — 4 Failures vor den
    Review-Fixes (3 × `MalformedReplyIntegrationTest`, 1 ×
    `ReplyXmlParserTest.replyLargerThanOneMegabyteIsRejectedBeforeParsing`).
  - `/tmp/opencode/task-156.3.3-fix-green.log:150-161` — 13 Tests in
    `MalformedReplyIntegrationTest` (4) und `ReplyXmlParserTest` (9) grün.
- Doku-Prüfung: `scripts/check-docs.sh --strict` →
  `/tmp/opencode/judge-156.3.3-check-docs.log` meldet
  `OK all top-level documents are linked in the index` und
  `OK all checked links (564) and anchors valid`;
  `/tmp/opencode/task-156.3.3-markdownlint.log` meldet
  `Summary: 0 issues in 0 files`.
- Keine neuen `TODO`/`FIXME`/`XXX`-Kommentare ohne Task:
  `grep -rnE "TODO|FIXME|XXX" frontend/src backend/src contract/src docs
  CHANGELOG.md README.md`
  → nur Regel-/Doku-Treffer in `docs/abnahme.md:93`, `docs/index.md:60`,
  `docs/project-start.md:269`, keine Code-Treffer.
- `git diff --check` → Exit 0; keine Platzhalter `{{…}}` in den neuen
  Dateien; keine Secrets/IP-Adressen in neuem Code/Config (nur
  Environment-Platzhalter `FRONTEND_DATASOURCE_PASSWORD:""`,
  `ARTEMIS_PASSWORD:""` in `frontend/src/main/resources/application.yml:25,33`,
  Test-Canary-Strings nur in Tests).
- Keine Draft-Dateien: `git status --porcelain=v1 -uall` listet nur die
  Task-Dateien (11 geändert, 30 neu), keine temporären Artefakte.
- Dokumentation im selben Task aktualisiert (uncommitted im Worktree):
  `CHANGELOG.md` (TASK-156.3.3-Eintrag), `README.md` (Abschnitt
  "Frontend walking skeleton"), `docs/SPECS.md` (Ergebnis-Key `errorCode`,
  Timeout-Errorcode `TIMEOUT`), `docs/architecture.md`
  (Frontend-Slice, Datenmodell, Scope), `docs/observability.md`
  (Trace-Propagation Rest→SOAP), `codemap.md`, `frontend/codemap.md`,
  `.slim/codemap.json`.

## Abnahmekriterien

| # | Kriterium | Erfüllt | Beleg |
|---|-----------|---------|-------|
| 1 | Frontend validiert Eingaben per SPECS und liefert 400 mit Fehlerobjekt für ungültige Eingabe | ja | `InputValidator.java:30-50` (JSON-Objekt mit Textfeldern `a`,`b`,`operator`; Operator-Allow-List via `CalculationContract.OPERATORS` `:44`), `:60-71` (`-?[0-9]+`, max. 100 Stellen ohne führendes Minus `:64-66`, Null-Operand `:68-70`), `CalculationController.java:54-59` (400 + `{code,message}`). Tests: `CalculationApiIntegrationTest.java:113-126` (assertGenericError 400, kein SOAP-Request, keine H2-Zeile, keine JMS-Nachricht), `:365-405` (36 ungültige Fälle: malformed JSON, fehlende/falsche Typen, Nicht-Ziffern, `+`, Leerzeichen, `-0`, `00`, 101 Stellen, unbekannter/großgeschriebener/leerer Operator), `:223-235` (100 Stellen akzeptiert). Spec-Abgleich: FR-3/7/9/34/38 in `docs/SPECS.md:79,83,85,110,114`; `ApiModels.java:11-12` (`ErrorResponse`). |
| 2 | `POST /api/calculate` liefert 202 mit UUID-Correlation-ID und sendet die Berechnung einwegig per SOAP mit Correlation-ID-Header | ja | `CalculationController.java:50-84` (UUID `:61`, Reply-Consumer vor Send armen `:64`, SOAP-Send `:69-74`, 202 + `{correlationId}` `:82-83`), `SoapClient.java:61-122` (POST an `<backend.uri>/ws` `:96`, SAAJ-SOAP-1.1-Envelope `:132-162`, Header `correlationId` `:139`, `traceparent`/`tracestate` `:140-145`, Body `calculationRequest` `a`,`b`,`operator` `:146-155`, HTTP 200 erforderlich `:105`), `FrontendProperties.java:12-37`. Test `CalculationApiIntegrationTest.java:128-176` (202, nur `correlationId`, UUID-Muster `:145-146`, SOAP POST `/ws`, `text/xml; charset=utf-8`, leerer SOAPAction, SOAP-Header `correlationId` gleich Antwort `:158-160`, Body-Felder `:163-168`, Done-Ergebnis `:170-174`). |
| 3 | `GET /api/results/{correlationId}` liefert 202 solange pending und 200 mit Status und Ergebnis oder Fehler, sobald aufgelöst | ja | `CalculationController.java:86-119`: pending → 202 `{"status":"pending"}` `:91-94`, aufgelöst → 200 `ResultResponse(status,result,errorCode)` `:95-98`, unbekannt → 404 `{"code":"NOT_FOUND","message":"Not found"}` `:107-108,126-129`, Timeout außerhalb 60-s-Grace → 404 `:110-113`, H2-Fehler → generisch 503 `:101-106,121-124`. Tests: `CalculationApiIntegrationTest.java:200-220` (202 pending bis Reply, dann 200 done), `:177-198` (error → 200, `result=null`, `errorCode`), `:237-242` (unbekannt 404), `:244-284` (gespeichert done/error/recent timeout 200, alter timeout 404), `:342-354` (H2-Ausfall 503). Spec-Abgleich: `docs/SPECS.md:141-154`, FR-30/31/38/39 `docs/SPECS.md:106,107,114,115`. |
| 4 | Frontend konsumiert Artemis-Replies per Correlation-ID mit 4-s-Timeout und persistiert Timeout-Zeilen | ja | `ReplyConsumer.java:57-75` (eigene JMS-Connection/Session/Selector-Consumer auf `calculator.results` mit `JMSCorrelationID = '…'` vor SOAP-Send `:62-67`), `:82-112` (Warteschleife bis Deadline, Abbruch/Consumer-Close `:106-111`), `:114-131` (nur `TextMessage`, XML-Parser, Fehler/Malformed ignoriert), `:133-141` (`expire` persistiert Timeout-Zeile), `:195-199` (`abort` entfernt Pending und schließt Consumer); `ReplyXmlParser.java:19,24-71` (1-MB-Cap, DTD/XXE/XInclude/externe Entities aus, Namespace/Element-Prüfung, `errorCode`/`result`); `PendingResults.java:51-98` (atomares `complete`/`expire`, PENDING-Guard), `:100-105` (60-s-Grace), `:107-116` (5-s-Sweep), `@EnableScheduling` `FrontendApplication.java:10`; `HistoryRepository.java:56-82` (Insert `timeout`/`TIMEOUT`/`result=NULL`/`owner=NULL`/`resolved_at`, Unique-Konflikt → Update auf `timeout`), `frontend/src/test/resources/schema.sql:11` (`correlation_id … UNIQUE`); Default `CALCULATOR_REPLY_TIMEOUT:4s` `application.yml:35-38` / `FrontendProperties.java:13`. Tests: `CalculationTimeoutIntegrationTest.java:96-149` (Default-4-s-Fenster 3500–8000 ms `:114-116`, Timeout-Zeile alle Felder `:122-132`, Late Reply ignoriert `:134-148`), `CalculationShortTimeoutIntegrationTest.java:101-149` (konfigurierbarer 300-ms-Timeout), `MalformedReplyIntegrationTest.java:106-180` (BytesMessage, kaputtes XML, DOCTYPE/External Entity → Timeout-Zeile; bestehende done-Zeile wird zu timeout überschrieben), `ReplyXmlParserTest.java:30-179` (gültige Result-/Error-Reply, Malformed, XXE/DTD/XInclude/Billion Laughs, 1-MB-Grenze), `CalculationShortTimeoutIntegrationTest.java:151-180` (SOAP-Client-/Server-Fault → generisch 503, Pending bereinigt, keine Zeile), `CalculationTransportFailureIntegrationTest.java:84-102` (Backend nicht erreichbar → 503, keine Zeile, kein Verbleib). Red→Green: `red-f1.log:147-188` → `fix-green.log:150-161`. |
| 5 | `GET /api/history` liefert die neuesten gespeicherten Einträge aus H2 | ja | `HistoryController.java:24-33` (200 Liste, H2-Fehler → generisch 503), `HistoryRepository.java:28-41` (`SELECT … ORDER BY id DESC LIMIT 10`), `HistoryRow.java:6-14` (Felder `id,a,b,operator,result,status,correlationId,owner`). Test `CalculationApiIntegrationTest.java:286-332` (12 Zeilen → 10, Reihenfolge id DESC, exakte Keys `:312-313`, `owner=null`, neueste/älteste Werte `:323-331`), `:334-340` (leere Historie → `[]`), `:342-354` (H2-Ausfall → generisch 503). Scope-Abgleich (global newest 10, owner/null bis M4): Task-Plan und `docs/architecture.md:190-204`. |
| 6 | Unit- und Integrationstests grün und PR mit `main` gemerged, Sync `0 0` | teilweise | Tests grün: eigener `./mvnw -B -ntp verify` Lauf oben (33/48/70, 0 Fehler, Exit 0). `origin/main...main` druckt aktuell `0 0`. **Offen:** die Änderungen sind im Worktree uncommittet (`git status --porcelain`: 11 geänderte, 30 neue Dateien), Branch/PR nicht vorhanden, damit weder Commit noch PR-Merge belegt (Prozessschritt nach Judge/Review/Doku, kein Code-Mangel — Auflage 1). |

## Befunde

Keine offenen Code-, Test- oder Doku-Mängel zu AC1–AC5 gefunden.

- **F1–F3 (Review, geschlossen):** Die Review-Findings und
  Regressionstests sind als Red→Green belegt:
  `/tmp/opencode/task-156.3.3-red-f1.log:147-188` (4 Failures:
  `MalformedReplyIntegrationTest` 3, `ReplyXmlParserTest` 1-MB-Grenze 1)
  → `/tmp/opencode/task-156.3.3-fix-green.log:150-161`
  (`MalformedReplyIntegrationTest` 4/4, `ReplyXmlParserTest` 9/9 grün)
  → eigener Verify-Lauf `judge-156.3.3-verify.log:1006,1013,1238`
  (beide Klassen grün, 70 Frontend-Tests gesamt). Code-Belege:
  `ReplyXmlParser.java:19,25-41,68-70` (1-MB-Cap, DTD/XXE-Guards,
  `null` bei malformed), `ReplyConsumer.java:82-141` (Nicht-Text-,
  kaputte und XXE-Replies werden ignoriert und laufen in den Timeout mit
  persistierter Timeout-Zeile), Tests
  `MalformedReplyIntegrationTest.java:106-180`,
  `ReplyXmlParserTest.java:30-179`.
- **Paladin-Review:** initiales NO-GO, nach Fix F1/F2/F3 plus
  Regressionstests GO; verbleibende N1–N8 sind als nicht-blockierend
  eingestuft und keine Auflagen dieses Tasks. Keine offenen
  Gate-Bedingungen aus früheren Gates festgestellt.
- **Trace-Vertrag (Bestandteil AC2/Plan):** `docs/observability.md:98-106`
  beschreibt Rest→SOAP-Trace; belegt in `SoapClient.java:77-121,175-238`
  (Parent aus Incoming-`traceparent`/`tracestate`, Server-Span `calculate`
  mit Attribut `correlationId`, Kind-Client-Span `soap-send`,
  Header aus Span-Kontext) und `TracePropagationIntegrationTest.java:90-158`
  (Trace-ID fortgesetzt, `tracestate` `vendor=value`, SOAP-`traceparent`
  referenziert Kind-Span des `calculate`-Spans). Grün im eigenen Lauf
  (`judge-156.3.3-verify.log:1136`).

## Hinweise (keine Auflage)

- Der 60-s-Sweep selbst ist nicht separat getestet; die Grace-Grenze ist
  über gespeicherte Timeout-Zeilen (30 s → 200, 61 s → 404) in
  `CalculationApiIntegrationTest.java:245-284` belegt, der Sweep-Code
  steht in `PendingResults.java:107-116`.
- Ein expliziter Parallel-/Fremd-Correlation-Isolationstest fehlt; der
  JMS-Selector ist in `ReplyConsumer.java:64-66` gesetzt und die
  Test-Replies tragen passende `JMSCorrelationID` (`JmsReplies.java:22-28`).
- Bei ungültigem/fehlendem Span sendet `SoapClient.java:175-178` ein
  `traceparent` mit Null-IDs; der Backend-Slice ignoriert ungültige Werte
  laut TASK-156.3.2. Kein AC-Bezug.
- Ein Fehler beim Persistieren der Timeout-Zeile wird nur auf Debug
  geloggt (`ReplyConsumer.java:136-139`); der Timeout bleibt 60 s aus dem
  Memory-Snapshot lesbar. Kein AC-Bezug.
- `docs/SPECS.md:118` (FR-42) spricht noch von „error object“, während
  Abschnitt 4 (`docs/SPECS.md:151-154`) und `:443` den Key `errorCode`
  führen. Funktion und Tests folgen Abschnitt 4/Task-Plan; nur
  Formulierung im FR-Text, nicht blockierend (M4/Spec-Pflege).

## Auflagen

- [ ] **A1 (zu AC6):** Änderungen sind auf dem Feature-Branch committet,
  ein PR gegen `main` ist mit grünen Checks gemerged und `main` ist mit
  `origin/main` synchron (`git rev-list --left-right --count origin/main...main`
  druckt `0 0`); danach AC6 in der Task-Datei abhaken. Erfüllt, wenn
  Commit auf `M7/task-156.3.3-frontend-rest`, PR-Nummer/Merge-Commit und
  der Sync-Befehl mit `0 0` belegt sind.

## Merge-Empfehlung

`merge after conditions` — AC1–AC5 sind vollständig belegt, alle
Review-Findings F1–F3 sind mit Red→Green-Nachweis geschlossen und es gibt
keine offenen Code-, Test- oder Doku-Mängel zu den ACs; vor dem Abhaken
von AC6 müssen Commit, PR-Merge und Sync `0 0` vollzogen und belegt werden
(derzeit uncommitteter Worktree, kein PR/Merge).
