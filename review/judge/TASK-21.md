# Judge-Votum TASK-21 — M1.3: Breite und Fehlerfälle (Neuprüfung)

- **Task:** TASK-21 (Abnahmekriterien #1–#2), mitgeprüft TASK-28 (F1/F4/F5)
- **Gate:** judge
- **Datum:** 2026-12-12
- **Geprüfter Stand:** Worktree `worktrees/m1-task-21-breadth`, Branch
  `M1/task-21-breadth`, Commit `7461e2f` (Nachbesserung zu `026e75e`)
- **Votum:** `pass` (ersetzt `fail-mit-Auflagen` vom Erstvotum)

## Eigener Nachweis

- `./mvnw test` → Exit 0, `BUILD SUCCESS`; Surefire backend 18 Tests,
  frontend 25 Tests, gesamt 43, 0 Failures (eigener Lauf; deckt sich mit dem
  Validator-Gate `./mvnw clean verify`, Exit 0).
- Keine neuen `TODO`-Kommentare ohne Task
  (`grep -rn TODO backend/src frontend/src services/webui tests/e2e` →
  keine Treffer).

## Auflagen aus dem Erstvotum — geschlossen

- **A1 (Null-Ergebnis):** geschlossen. `CalculationServiceTest.java:44-48`
  beweist `5 sub 5 = 0` und `-3 add 3 = 0`; `:51-58` lehnt Null-Operanden für
  add/sub/mul beidseitig ab; `:61-69` unterscheidet Null-Dividend
  (`INVALID_OPERAND`) und Null-Divisor (`DIVISION_BY_ZERO`).
- **A2 (Timeout-Anzeige):** geschlossen. `WebUiTimeoutMessageTest.java:24-29`
  prüft die Texte „calculation not answered" und „Berechnung nicht
  beantwortet" in `services/webui/app.js` (`:12,24`); `:32-37` prüft die
  Rendering-Zuweisung `data.status === "timeout"` →
  `resultArea.textContent = t("timeout")` (`app.js:73,76` — statischer
  Quelltest, da die WebUI keinen JS-Testrunner hat, so im Test dokumentiert).
  Serverseitig bestätigt `PendingResultsTest.java:63-65` Status und
  Error-Code `timeout`.
- **A3 (`CleanupCli.run`):** geschlossen. Fünf Tests in
  `CleanupCliTest.java:130-183`: Dry-Run-Standard (`:130`), `--apply` mit
  Bestätigung (`:141`), Abbruch ohne Bestätigung (`:152`), weniger als 10
  Zeilen (`:163`), unbekanntes Argument → Exit 2 (`:174`). Geprüft über die
  neue Connection-Überladung in `CleanupCli.java`, die dieselbe
  `parseApply`/`apply`-Logik wie der öffentliche `run`-Einstieg nutzt.

## Abnahmekriterien

- **#1 Jede Regel aus SPECS Abschnitt 5 (§6 Rechenregeln in aktueller
  Nummerierung, plus Beschreibung) hat einen Test: erfüllt.** Vier Operatoren
  (`CalculationServiceTest.java:23`), BigInteger/100 Stellen exakt
  (`:96`), negative Operanden (`:38`), Truncation (`:33`), Division durch
  null / Null-Operand (`:44-77`, `CalculationInputValidatorTest.java:28-41`),
  Operandenlänge (`CalculationServiceTest.java:84`),
  DE/EN-Umschalter (`tests/e2e/calculator.robot:32`, `app.js:29,41-44`),
  Timeout-Anzeige (A2 oben).
- **#2 Cleanup behält genau die letzten 10 Einträge: erfüllt.**
  `CleanupCli.java:35` (`KEEP = 10`), `SELECT ... FOR UPDATE` in einer
  Transaktion; `CleanupCliTest.java:51-59` (15 → genau IDs 15–6), `:71-77`
  (<10 = No-Op), `:80-88` (höchste IDs), `:91-118` (Seralisierung), plus
  `run`-Tests (A3).

## TASK-28 (F1/F4/F5) — weiterhin geschlossen

- **F1:** `services/webui/app.js:66` `encodeURIComponent(correlationId)`.
- **F4:** Testklassen unter `src/test` (Backend `CalculationServiceTest`,
  Frontend Cleanup/Pending/Reply/Validator/WebUi), `spring-boot-starter-test`
  in beiden Modul-POMs.
- **F5:** `ReplyConsumerTest.java:39` (halb initialisierte Verbindung wird
  geschlossen), `:65` und `PendingResultsTest.java:29` (doppelte
  Correlation-IDs abgelehnt).

## Offene Hinweise (keine Auflagen)

- `--help` fehlt weiterhin: `CleanupCli.java` (`parseApply`) kennt nur
  `--apply`/`cleanup`, alles andere → Exit 2. In SPECS FR-19 nicht gefordert.
- Dokumentation: Weder `026e75e` noch `7461e2f` ändern
  `README.md`/`CHANGELOG.md`; das ist Aufgabe des nachfolgenden
  Documentation-Gates (chronicler), kein Judge-Mangel.
- §5/§6-Nummerierungsdrift im Kriterium #1 im Erstvotum vermerkt;
  gegen §6 + Beschreibung geprüft.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
