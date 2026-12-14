# M4 certificate and telemetry tests (TASK-34.7.10.3)

Automated checks for the certificate design (CERT-1 to CERT-4) and the
telemetry visibility design (OTLP-1 to OTLP-3) of
`docs/design-per-user-history-and-test-design.md` sections 7.6 and 7.7, plus
the API token negatives API-2 (expired token) and API-6 (missing token) of
section 7.2.

## Files

- `cert_telemetry.sh` - CERT and OTLP checks against the running stack.
- `api_token_checks.sh` - API-2 and API-6 against the frontend booted with an
  in-memory H2 database and a local test issuer (same harness as `tests/m4`).
- `src/m4/SecurityTokenChecks.java` - the API token main of the second suite.
- `run.sh` - runs both suites.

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
