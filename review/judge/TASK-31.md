# Judge-Votum TASK-31 — M3: microservices

- **Task:** TASK-31 (Beschreibung in
  `backlog/tasks/task-31 - M3-microservices.md`; im Backlog sind keine
  Abnahmekriterien hinterlegt — `backlog task view TASK-31 --plain` →
  „No acceptance criteria defined“ —, die Kriterien unten sind daher aus
  der Aufgabenbeschreibung, `docs/SPECS.md` (FR-37, FR-39) und dem
  übermittelten Nachweisumfang abgeleitet)
- **Gate:** judge
- **Datum:** 2026-12-12
- **Geprüfter Stand:** Worktree `worktrees/m3-microservices`, Branch
  `M3/microservices`, HEAD `c25b6fa` (`6067fd7` smith,
  `c25b6fa` warden; Basis `540ce99`)
- **Votum:** `pass`

## Eigener Nachweis

- Eigener Lauf `./mvnw clean verify` → Exit 0, 59 Tests, Failures/Errors 0
  (Backend 18 + RemoteCalculator 7 + Operator 9 + Frontend 25);
  deckt sich mit Validator-Artefakt `tmp/validator/01-verify.log`
  (BUILD SUCCESS).
- Eigener Lauf `bash scripts/demo.sh` gegen den laufenden Stack →
  Exit 0, alle Checks PASS, `DEMO: all checks passed`
  (deckt sich mit `tmp/validator/04-demo.log`).
- Eigener Lauf `bash tests/observability/trace_propagation.sh` →
  Exit 0, Trace `8dfe3d77…` frontend → backend mit
  `correlation.id`-Attribut. (Das Validator-Artefakt
  `tmp/validator/05-observability.log` zeigt einen früheren
  Fehlschlag `ambiguous otel collector` durch einen parallelen
  Fremdstack; der eigene Folgelauf gegen genau einen
  `m3-microservices_otel-collector_1` ist grün.)
- `podman compose config` → Exit 0; `podman ps` zeigt alle vier
  Container `m3-microservices_operator-{add,sub,mul,div}_1` Up.
- Keine neuen `TODO`/`FIXME` ohne Task
  (`git diff 540ce99..HEAD | grep TODO` → keine Treffer).

## Kriterien (aus Beschreibung/Spec/Nachweisumfang abgeleitet)

- **Backend routet an vier Operator-Services, je ein Operator aus
  einem Image: erfüllt.** `RemoteCalculator.java:27,37-46` baut je
  Operator einen festen Client; `podman-compose.yml:69-139` definiert
  `operator-add/sub/mul/div` aus demselben
  `services/backend/Containerfile.operator` mit je einem
  `CALCULATOR_OPERATOR`; `OperatorCalculator.java:30-37,43-46` bindet
  jede Instanz an genau einen Operator und weist fremde Operatoren
  ab.
- **Intern HTTP/JSON mit 1-s-Timeout: erfüllt.**
  `OperatorController.java:21-24` (`POST /calculate`, JSON);
  `RemoteCalculator.java:33-34,58-63` (Connect-/Read-Timeout aus
  Konfiguration, JSON-Post); `CalculatorProperties.java:22` und
  `backend/src/main/resources/application.yml:36` setzen 1 s.
- **SOAP+JMS-Vertrag zum Frontend unverändert: erfüllt.**
  `git diff 540ce99..HEAD -- contract frontend` → leer; im Endpoint
  ersetzt nur die interne Naht `CalculationService` durch `Calculator`
  (`CalculationEndpoint.java:59,103-110`), Antwortweg unverändert über
  H2 + ReplyPublisher.
- **Fehler → `SERVICE_UNAVAILABLE`-Antwort, kein stilles Timeout:
  erfüllt.** `RemoteCalculator.java:64-77` bildet Transportfehler,
  Nicht-2xx, leere/fehlerhafte und nichtparsebare Antworten auf
  `SERVICE_UNAVAILABLE` ab; `CalculationEndpoint.java:109-111`
  publiziert daraus eine Fehlerantwort mit der Correlation-ID auf
  dieselbe Reply-Queue. Unit-Tests
  `RemoteCalculatorTest.java:80-133` decken Nicht-2xx, Abweisung,
  Down und Timeout ab (alle im eigenen `verify`-Lauf grün); der
  übermittelte Live-Nachweis (Halten von `operator-mul` →
  `SERVICE_UNAVAILABLE`) passt zu diesem Pfad.
- **Allow-List, keine Interpolation von Nutzereingaben ins Routing:
  erfüllt.** `RemoteCalculator.java:27` (`ALLOWED_OPERATORS` =
  add/sub/mul/div), `:37-45` Iteration nur über diese Namen,
  `:51-54` sonst `UNKNOWN_OPERATOR`; URLs stammen aus Konfiguration
  (`application.yml:38-41`, `podman-compose.yml:64-67`).
- **Vier Operatoren live korrekt: erfüllt.** `demo.sh`-Lauf (eigen
  und Validator, `tmp/validator/04-demo.log`) gegen den Stack mit
  `CALCULATOR_DISPATCH=remote` (`podman-compose.yml:63`):
  add 5, sub 6, mul 42, div 5, negativ 1, Trunkierung -3,
  40-stellig exakt, Null-Ergebnis 0, Fehlerfälle 400.
- **Dokumentation:** Die beiden Commits ändern weder `README.md`
  noch `CHANGELOG.md`; das ist Aufgabe des nachfolgenden
  Documentation-Gates (chronicler), kein Judge-Mangel
  (Präzedenzfall `review/judge/TASK-21.md`).

## Auflagen aus früheren Gates

Keine offenen. Dies ist das erste Judge-Votum zu TASK-31
(`grep -rn TASK-31 review/` vor diesem Votum → keine Treffer; die
Task-Kommentare enthielten vor diesem Votum kein Gate-Votum); das
Test-Gate (Validator) ist mit den oben genannten Läufen geschlossen.

## Auflagen

Keine.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
