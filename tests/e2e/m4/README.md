# M4 browser login and session tests (TASK-34.7.10.2)

Robot Framework + Browser Library suite for the design checks **LOGIN**,
**LOGOUT**, **RELOAD**, **AUTH-REFRESH-CC** and **VC-11** over the HTTPS entry
point on port 8443 (`docs/design-per-user-history-and-test-design.md` §7.1,
`docs/design-login-and-token-propagation.md` §12).

## Files

- `login_session.robot` — browser checks against the running stack.
- `transport_e2e.robot` — full-stack transport proof: PARALLEL-ISO-1 over the
  real SOAP/JMS path, the division guard and the SOAP-hop token exchange.
- `assertion_selfcheck.robot` — counter-check of the assertions without a
  stack: each assertion is fed a valid fixture and the mutated fixture and
  must reject the mutation (`docs/testing.md` §4).
- `resources/m4_variables.resource` — configuration, all overridable by
  environment variables.
- `resources/m4_assertions.resource` — the assertions, free of Browser
  keywords so the self-check runs without a browser.
- `run.sh` — runner (`selfcheck`, `browser`, `transport` or `all`).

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

# full-stack transport proof (three principals, real SOAP/JMS path):
M4_USER1_PASSWORD=... M4_USER2_PASSWORD=... M4_ADMIN_PASSWORD=... \
    bash tests/e2e/m4/run.sh transport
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
| Calculate Button Sends Csrf And Shows The Result | TASK-34.7.13 AC2 (the `#calculate` button posts with the CSRF header, renders the result and the history row; a header-less POST is rejected) |

`transport_e2e.robot` proves:

| Case | Design check |
| --- | --- |
| Parallel Round Keeps Principals Isolated | PARALLEL-ISO-1 over the real SOAP/JMS path (owner-only delivery, uniform foreign 404, listing attribution) |
| Division By Zero Is Refused Without A Stored Row | division guard (the zero operand is refused before the SOAP hop) |
| Soap Hop Exchanges The User Token Into A Backend Token | VC-4 (IdP token-exchange grant plus an accepted backend result), no anonymous fallback |

It signs in `user1`, `user2` and `admin` in three browser contexts and reads
their passwords from `M4_USER1_PASSWORD`, `M4_USER2_PASSWORD` and
`M4_ADMIN_PASSWORD` (never stored here). `M4_IDP_CONTAINER` (default
`task-34-authentication_idp_1`) is read for the token-exchange evidence.

## Preconditions and limits

- **AUTH-REFRESH-CC is skipped by decision.** The IdP client `frontend`
  keeps `access_token_lifetime` 3600 s. The BFF refreshes proactively at half
  life or when less than 300 s remain (`SessionPolicyTest`), so a browser run
  would have to wait about 30 minutes. On top of that, a freshly issued
  refresh token carries `nbf = iat + 2520 s` (TASK-34.7.6.1 finding F1,
  TASK-60), which is later than the 1800 s proactive threshold: with nbf
  enforced the proactive refresh is rejected with "Token is not valid yet".
  The human decided on 2026-12-14 (TASK-60) that the silent-refresh proof
  stays at unit level and the browser AC is dropped. The case therefore
  skips with an explicit message unless a very short lifetime is configured.
  Unit proof: `frontend/src/test/java/io/github/mcchaos/distributedcalculator/frontend/session/BffSessionServiceTest.java`
  (`proactiveRefreshRotatesTheTokenAndRestartsTheRollingWindows`) and
  `.../session/SessionPolicyTest.java` (`refreshIsProactiveAtHalfLife`,
  `refreshIsOnDemandWhenLessThanThreeHundredSecondsRemain`).
- The browser context sets `ignoreHTTPSErrors` **only** for the browser
  (invariant I8). Chain and expiry checks are the certificate tests of
  TASK-34.7.10.3, not this suite.
- Credentials are never stored here. Use the synthetic users from
  `secrets/idp/bootstrap/users.json` and pass the password in the environment.
