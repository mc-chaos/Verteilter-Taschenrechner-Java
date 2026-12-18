# M4 certificate and telemetry tests (TASK-34.7.10.3)

Automated checks for the certificate design (CERT-1 to CERT-4) and the
telemetry visibility design (OTLP-1 to OTLP-3) of
`docs/design-per-user-history-and-test-design.md` sections 7.6 and 7.7, plus
the API token negatives API-2 (expired token) and API-6 (missing token) of
section 7.2 and the mTLS negatives MTLS-1 to MTLS-8 of TASK-70.

## Files

- `cert_telemetry.sh` - CERT and OTLP checks against the running stack.
- `mtls_negative.sh` - mTLS negative checks against the running stack
  (TASK-70): no client certificate and a foreign client certificate are
  rejected, while an invalid service token is refused over a valid mTLS
  connection.
- `api_token_checks.sh` - API-2 and API-6 against the frontend booted with an
  in-memory H2 database and a local test issuer (same harness as `tests/m4`).
- `src/m4/SecurityTokenChecks.java` - the API token main of the second suite.
- `run.sh` - runs all three suites.

## Run

From the project root, with the task stack started:

```bash
bash tests/security/run.sh
```

Exit code `0` means every check passed, `1` at least one failed, `2` a check
was skipped because the stack or the unversioned operator material was not
available.

## What it proves

**CERT** (never disables verification, invariant I8):

- **CERT-1:** the HTTPS entry point answers with the dev CA pinned
  (`curl --cacert secrets/step-ca/certs/root_ca.crt`).
- **CERT-2:** the same request without the pin fails certificate
  verification.
- **CERT-3:** the leaf chain validates to the dev CA, lies in its validity
  window, is short-lived (about 24 h, ADR-011), and an expired chain
  (`openssl verify -attime notAfter+1h`) or a wrong CA is rejected.
- **CERT-4:** the IdP discovery document loads through nginx with the
  expected issuer; nginx verifies the IdP upstream against the step-ca root,
  so a successful fetch proves the anchor is in use.

**OTLP** (metric `otelcol_receiver_accepted_spans`, ADR-014):

- **OTLP-1:** a valid `otlp-collector` token is accepted (HTTP 200) and
  raises accepted spans by 1.
- **OTLP-2:** an invalid token and a missing token are dropped (HTTP 401,
  delta 0).
- **OTLP-3:** an API access token (audience `backend`) is dropped at
  `/otlp/` (HTTP 401, delta 0) - audience separation.

**API** (frontend harness):

- **API-2:** an expired token, signed by a trusted test key, is rejected with
  401 on `/api/history` and `/api/results/{id}`.
- **API-6:** no token is rejected with 401 on both paths and discloses no
  history. Both are paired with valid-token counter-checks.

**MTLS** (`mtls_negative.sh`, TASK-70):

- **MTLS-1:** the WebUI client certificate is accepted by the frontend
  (positive control), so the following failures are not just a broken link.
- **MTLS-2:** a request without a client certificate fails the TLS handshake.
- **MTLS-3:** a client certificate from a foreign, self-signed CA fails the
  TLS handshake.
- **MTLS-4/5:** the operator service answers 401 without a bearer token and
  with an invalid bearer token, even over a valid mTLS connection.
- **MTLS-6:** the frontend answers 401 to an invalid bearer token.
- **MTLS-7:** the operator service accepts a valid service token over mTLS
  (200), so the 401 cases are not green merely because the route is broken.
- **MTLS-8:** the tampered copy of that token is rejected (401). Without
  MTLS-7 this alone would be vacuous.

The valid-token pair needs `curl` on the host, `jq` and the unversioned
`M4_BACKEND_CONF` (`secrets/idp/backend.conf`) with
`IDP_BACKEND_CLIENT_SECRET` set. If `curl`, `jq`, that file or the secret
in it is missing, MTLS-7/8 are skipped with that reason; if the material
is present but unreadable, cannot be sourced, or the token request to the
IdP at `M4_BASE_URL` fails (IdP unreachable, wrong client secret or scope),
MTLS-7/8 fail instead of skipping. The client secret is passed to curl
over stdin, never on the command line, and the tampered token must be
non-empty before its expected 401 counts.

Certificate verification is never disabled (invariant I8): every request pins
the step-ca root with `--cacert`.

## Configuration

All paths are overridable by environment variables (`M4_BASE_URL`,
`M4_DEV_CA`, `M4_WEBUI_CONTAINER`, `M4_FRONTEND_CONF`,
`M4_BACKEND_CONF`, `CONTAINER_CMD`). The OTLP checks read the IdP
client secrets from the separate unversioned `secrets/idp/frontend.conf`
and `secrets/idp/backend.conf` files; they are sourced and never
printed. The collector
metrics port is not published to the host, so the metrics are read with
`curl` from inside the WebUI container on `calc-net`.

## Limits

- OTLP deltas assume no concurrent telemetry producer on the shared stack; a
  parallel lane exporting spans at the same moment can shift the counter.
- Certificate renewal itself is a 24 h daemon cycle and is not observed; the
  short lifetime and the validity window are checked instead.
