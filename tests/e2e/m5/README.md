# M5 acceptance harness (TASK-40.1)

Repeatable Playwright harness for the human acceptance of the distributed
calculator. Robot Framework drives the WebUI through the Browser library
(Playwright); the project's E2E route is described in
[docs/robotframework-atdd.md](../../../docs/robotframework-atdd.md).

Four rounds run against the compose stack, one per basic operation:

| Round | Operation      | Operator |
|-------|----------------|----------|
| 1     | addition       | `add`    |
| 2     | subtraction    | `sub`    |
| 3     | multiplication | `mul`    |
| 4     | division       | `div`    |

Every round:

- draws random whole-number operands in `[1, M5_MAX_OPERAND]` (never zero),
- computes the expected result independently in
  [`resources/rounds.py`](resources/rounds.py) (division truncates toward
  zero, matching `BigInteger.divide`),
- reads the trace tag `<meta name="traceparent">` from the freshly loaded
  initial HTML and parses its trace ID,
- stores operands, expected result, displayed result and trace ID as one
  JSON line in `${M5_RESULT_DIR}/rounds.jsonl`,
- fails when the trace tag is missing or malformed, or when the displayed
  result differs from the expectation.

The page is reloaded before every round, so its round counter is zero and the
round runs under exactly the trace ID read from that page load. Each record is
the basis for the trace assertions of TASK-40.4.

## Entry point

nginx on `https://localhost:8443` (TLS, sole published port, ADR-011).
Override with `M5_BASE_URL`. The browser context sets `ignoreHTTPSErrors=True`
for the dev certificate; chain and expiry checks stay in the certificate tests.

## Running

Project-local venv (never global):

```bash
python3 -m venv tmp/m5/venv
tmp/m5/venv/bin/pip install -r tests/requirements.txt
tmp/m5/venv/bin/rfbrowser init
```

Then, from the project root:

```bash
bash tests/e2e/m5/run.sh selfcheck   # helper counter-check, no stack
IDP_TEST_PASSWORD=... bash tests/e2e/m5/run.sh rounds   # four rounds
IDP_TEST_PASSWORD=... bash tests/e2e/m5/run.sh all
```

`IDP_TEST_USER` defaults to `user1@example.com`; the password comes from the
unversioned `secrets/idp/bootstrap/users.json` and is only passed in the
environment. `M5_SEED=<n>` reproduces a run exactly.

## Evidence

The Robot output under `tmp/robot-m5/` and the round records are not permanent
references. Per [docs/testing.md](../../../docs/testing.md) section 9, record
the command, exit code and meaningful output in the backlog task or under
`docs/nachweise/<task-id>.md`.
