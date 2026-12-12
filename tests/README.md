# E2E-Tests (Robot Framework + Browser Library)

End-to-End-Tests für den Walking Skeleton des verteilten Taschenrechners.
Das einzige Eingangsportal ist nginx auf `http://localhost:8080/`.

## Installation (projektlokal, nie global)

Vom Projekt-Root aus:

```bash
python3 -m venv .venv
.venv/bin/pip install -r tests/requirements.txt
.venv/bin/rfbrowser init
```

`rfbrowser init` lädt Node und die Playwright-Browser nach. Es braucht
Netzzugang; ohne Netz schlägt es fehl und die Tests können nicht laufen.

## Ausführung

Die Tests laufen gegen einen bereits gestarteten Stack (Port 8080):

```bash
.venv/bin/robot --outputdir tmp/robot tests/e2e
```

Nur Syntax und Keyword-Namen prüfen, ohne den Stack anzufassen:

```bash
.venv/bin/robot --dryrun --outputdir tmp/robot tests/e2e
```

Die Robot-Ausgaben (`output.xml`, `log.html`, `report.html`) landen unter
`tmp/robot/` (gitignored).

## Aufbau

- `tests/e2e/calculator.robot` — Testfälle: Multiplikation inkl. Verlauf,
  Division durch Null, ungültiger Operand, Sprachumschaltung (DE/EN, persistiert
  über `localStorage`).
- `tests/e2e/resources/variables.resource` — URL, Browser, Timeout und die
  Locator-/Label-Konstanten aus `services/webui/`.
