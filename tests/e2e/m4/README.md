# M4 browser login and session tests (TASK-34.7.10.2)

Robot Framework + Browser Library suite for the design checks **LOGIN**,
**LOGOUT**, **RELOAD**, **AUTH-REFRESH-CC** and **VC-11** over the HTTPS entry
point on port 8443 (`docs/design-per-user-history-and-test-design.md` §7.1,
`docs/design-login-and-token-propagation.md` §12).

## Files

- `login_session.robot` — browser checks against the running stack.
- `assertion_selfcheck.robot` — counter-check of the assertions without a
  stack: each assertion is fed a valid fixture and the mutated fixture and
  must reject the mutation (`docs/testing.md` §4).
- `resources/m4_variables.resource` — configuration, all overridable by
  environment variables.
- `resources/m4_assertions.resource` — the assertions, free of Browser
  keywords so the self-check runs without a browser.
- `run.sh` — runner (`selfcheck`, `browser` or `all`).

## Setup (project-local)

```bash
python3 -m venv tmp/m4browser/venv
tmp/m4browser/venv/bin/pip install -r tests/requirements.txt
tmp/m4browser/venv/bin/rfbrowser init   # downloads Node and the browsers
```

`rfbrowser init` needs network access.

## Run

```bash
# no stack needed:
bash tests/e2e/m4/run.sh selfcheck

# against the task stack, with a synthetic IdP user:
IDP_TEST_PASSWORD=... bash tests/e2e/m4/run.sh browser
```

The browser suite restarts the frontend and the WebUI container to prove the
session lifecycle; do not run it concurrently with another lane on the same
stack.

## What each case proves

| Case | Design check |
| --- | --- |
| Browser Login Over Https Entry Point | LOGIN-1, LOGIN-2 (cookie flags, opaque value, no token in storage) |
| Page Reload Preserves The Session | RELOAD-1 |
| Rp Initiated Logout Ends Idp And Application Session | LOGOUT-1, VC-10 |
| State Changing Request Without Csrf Token Is Rejected | VC-11 |
| Cross Site Post Does Not Ride The Session | VC-11 |
| Webui Restart Preserves The Session | session lifecycle (nginx restart) |
| Frontend Restart Ends The Session | session lifecycle (frontend process restart) |
| Access Token Is Silently Renewed | AUTH-REFRESH-CC, VC-1 |

## Preconditions and limits

- **AUTH-REFRESH-CC** needs the IdP client `frontend` configured with a
  deliberately short `access_token_lifetime` (<= 120 s) and
  `M4_ACCESS_TOKEN_LIFETIME` set to the same value. Otherwise the case is
  skipped with an explicit message: it would not prove a renewal.
- The browser context sets `ignoreHTTPSErrors` **only** for the browser
  (invariant I8). Chain and expiry checks are the certificate tests of
  TASK-34.7.10.3, not this suite.
- Credentials are never stored here. Use the synthetic users from
  `secrets/idp/bootstrap/users.json` and pass the password in the environment.
