# Judge-Votum TASK-30 — M2: Demo

- **Task:** TASK-30 (Beschreibung in
  `backlog/tasks/task-30 - M2-demo.md:12`; im Backlog sind keine
  Abnahmekriterien hinterlegt — `backlog task view TASK-30 --plain` →
  „No acceptance criteria defined“ —, die Kriterien unten sind daher aus
  der Aufgabenbeschreibung und dem übermittelten Nachweisumfang abgeleitet)
- **Gate:** judge
- **Datum:** 2026-12-12
- **Geprüfter Stand:** Worktree `worktrees/m2-demo`, Branch `M2/demo`,
  HEAD `567642f` (`be948ff` warden `scripts/demo.sh`, `567642f`
  governance README/CHANGELOG)
- **Votum:** `pass`

## Eigener Nachweis

- Eigener Lauf `bash scripts/demo.sh` gegen den laufenden Stack →
  Exit 0, 12× `PASS`, `history count: 10`, `DEMO: all checks passed`
  (deckt sich mit Validator-Log
  `tmp/validator/20261212-023924-task30/demo.log:1-131`).
- `curl -s http://localhost:8080/` → HTTP 200 (WebUI erreichbar);
  `bash -n scripts/demo.sh` → Exit 0.
- Validator-Artefakte: `verify.log` → `BUILD SUCCESS` (43 Tests,
  Backend 18 + Frontend 25, Failures/Errors 0), `compose-config.log`
  und `podman compose config` → Exit 0.
- Keine neuen `TODO`-Kommentare ohne Task (`git diff be948ff^..567642f`
  und grep über `scripts/demo.sh`, `README.md`, `CHANGELOG.md` → keine
  Treffer).

## Kriterien (aus Beschreibung/Nachweisumfang)

- **Full Stack / WebUI gelaufen: erfüllt.** Das Skript verweigert den
  Start ohne erreichbares WebUI (`scripts/demo.sh:10-13`) und läuft
  gegen `BASE_URL` (Default `http://localhost:8080`, `:4`); eigener
  Lauf und Validator-Lauf Exit 0 (s. o.). `compose-config.log` listet
  den vollständigen Stack (webui, frontend, backend, h2, artemis,
  otel-collector).
- **Vier Operatoren: erfüllt.** add/sub/mul/div mit exakten
  Ergebnissen 5/6/42/5 (`scripts/demo.sh:86-116`;
  `demo.log:1-20` und eigener Lauf).
- **Negative und Trunkierung: erfüllt.** `-2 + 3 = 1` und
  `-7 / 2 = -3` (`scripts/demo.sh:118-132`; `demo.log:21-30`).
- **40-stelliger Operand: erfüllt.** Ergebnis
  `1111111111111111111111111111111111111112` im Lauf belegt
  (`demo.log:31-35`, eigener Lauf); das Skript prüft `done` und ein
  nichtleeres Ergebnis (`scripts/demo.sh:134-141`).
- **Gültiges Null-Ergebnis: erfüllt.** `5 - 5 = 0` als `done/result=0`
  (`scripts/demo.sh:143-149`; `demo.log:36-40`).
- **Fehlerfälle mit 400-Codes: erfüllt.** Null-Operand,
  Division durch null und nichtnumerisch je `400 INVALID_OPERAND`,
  101-stellig `400 OPERAND_TOO_LONG` (`scripts/demo.sh:151-186`;
  `demo.log:41-56`).
- **History-Ausgabe: erfüllt.** Skript gibt History aus und zählt
  10 Zeilen (`scripts/demo.sh:188-192`; `demo.log:57-131`,
  eigener Lauf `history count: 10`).
- **Evidence statt Screenshots: erfüllt.** „screenshots/evidence“ ist
  durch die genannten Laufnachweise (Validator-Logs) und das im README
  abgedruckte Beispielergebnis (`README.md:88-104`) belegt; es liegen
  keine Screenshot-Dateien im Repo (`git ls-files` → keine
  png/jpg-Treffer) — als Evidence-Variante gewertet, kein Mangel.
- **Dokumentation im selben Task: erfüllt.** Demo-Abschnitt mit
  Startbefehlen und Beispielausgabe (`README.md:74-104`), CHANGELOG-
  Eintrag (`CHANGELOG.md:39-41`), beide in `567642f`.

## Auflagen aus früheren Gates

Keine. Dies ist das erste Judge-Votum zu TASK-30
(`grep -rn TASK-30 review/` → keine Treffer vor diesem Votum); das
Test-Gate (Validator) ist mit den oben genannten Läufen geschlossen.

## Auflagen

Keine.

Nur Abnahmekriterien und Nachweise geprüft, nicht Stil oder Architektur.
