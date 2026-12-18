# Test automation (ATDD)

[README](../README.md) → [docs/index.md](index.md) →
**robotframework-atdd.md**

The project automates acceptance tests with Robot Framework. Acceptance
criteria of a task become executable test cases; the Robot suites form the
ATDD layer next to the JUnit unit tests and the shell suites described in
[testing.md](testing.md).

## Location and structure

- `tests/e2e/calculator.robot` — WebUI acceptance: multiplication including
  the history, division by zero, an invalid operand and the DE/EN language
  switch persisted in `localStorage`.
- `tests/e2e/resources/variables.resource` — URL, browser, timeout and the
  locator/label constants taken from `services/webui/`.
- `tests/e2e/m4/` — M4 browser login and session tests plus the full-stack
  transport proof; structure and cases are described in
  `tests/e2e/m4/README.md`.

## Installation (project-local)

From the project root:

```bash
python3 -m venv .venv
.venv/bin/pip install -r tests/requirements.txt
.venv/bin/rfbrowser init
```

`rfbrowser init` downloads Node and the Playwright browsers; it needs
network access. The versions are pinned in `tests/requirements.txt`
(`robotframework==7.5.1`, `robotframework-browser==21.1.0`).

## Running

Against a running stack over the HTTPS entry point
`https://localhost:8443` (the browser context must trust the dev CA; see the
[README](../README.md)):

```bash
.venv/bin/robot --outputdir tmp/robot tests/e2e
```

The M4 suites have their own runner:

```bash
bash tests/e2e/m4/run.sh selfcheck   # assertion counter-check, no stack
bash tests/e2e/m4/run.sh browser     # browser login/session checks
bash tests/e2e/m4/run.sh transport   # full-stack SOAP/JMS proof
```

To check only syntax and keyword names without touching the stack:

```bash
.venv/bin/robot --dryrun --outputdir tmp/robot tests/e2e
```

The Robot outputs (`output.xml`, `log.html`, `report.html`) land under
`tmp/robot/` (gitignored).

## Evidence

The Robot output is not a permanent reference. Per
[testing.md](testing.md) section 9, record the executed command, the exit
code and the meaningful output in the task, or a summary under
`docs/nachweise/<task-id>.md`.
