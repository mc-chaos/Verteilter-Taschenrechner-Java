# IdP configuration (Rauthy 0.38.3)

The identity provider is pinned in [ADR-010](../../docs/adr/ADR-010-rauthy-as-identity-provider.md).
This directory holds the versioned configuration; it contains no secret
values (invariant I7).

## Files

- `rauthy.cfg` - server configuration: HTTPS on 8443 inside `calc-net`,
  public URL `localhost:8443`, proxy mode, WebAuthn origin, and the section 2
  lifetimes of the fine concept.
- `bootstrap/*.json.tpl` - declarative bootstrap templates for roles, groups,
  scopes, users, clients and the bootstrap API key. Placeholders are replaced
  at runtime; `service_keys.json.tpl` is rendered as the file name Rauthy
  reserves for API keys.

## Operator material (unversioned, I7)

`scripts/idp-init.sh` writes:

- `secrets/idp/operator.conf` - encryption key, Raft/API secrets and the
  bootstrap user passwords. It is passed to the container through `env_file`.
- `secrets/idp/bootstrap/*.json` - the rendered bootstrap files, mounted
  read-only at `/app/bootstrap`.
- `secrets/idp/frontend.conf` - `IDP_FRONTEND_CLIENT_SECRET` (BFF OAuth2
  client), loaded only by the frontend service through `env_file`.
- `secrets/idp/backend.conf` - `IDP_BACKEND_CLIENT_SECRET`, loaded only by
  the backend service through `env_file`.
- `secrets/idp/cleanup.conf` - `IDP_CLEANUP_CLIENT_SECRET` (cleanup job
  identity), loaded only by the `cleanup` service through `env_file`. The
  one-shot job runs in its own profile:
  `podman compose --profile cleanup run --rm cleanup --apply`.

The client secrets are split per service so that no container can read
another service's secret and mint a token for it (ADR-012, invariant I3).
An older setup that kept the cleanup secret in `frontend.conf` is migrated
by `scripts/idp-init.sh`, which moves the line into `cleanup.conf` without
printing the value.
The operator writes them from the Rauthy client secrets (Admin API or UI);
they are never versioned (I7). The legacy combined file
`secrets/idp/clients.conf` is no longer mounted by compose and is
removable: `tests/security/cert_telemetry.sh` now reads the split
files (`frontend.conf` / `backend.conf`, overridable via
`M4_FRONTEND_CONF` / `M4_BACKEND_CONF`).

These paths are gitignored and excluded from every build context by
`.containerignore`. Client secrets are not written by the script: Rauthy
generates them (`"secret": "generate"`) and stores them encrypted in the
`idp-data` volume; provisioning them to the workloads is TASK-34.7.3.2.

## Clients (design section 5)

| Client | Flow | Audience | Scope | Access token |
|--------|------|----------|-------|--------------|
| `frontend` | authorization_code, refresh_token, token-exchange, PKCE S256 enforced | `frontend` | `openid profile` | 3600 s |
| `backend` | client_credentials | `backend` | none | 300 s |
| `operator-service` | client_credentials | `operator-service` | `operator:invoke` | 300 s |
| `cleanup-job` | client_credentials | `cleanup-job` | none | 300 s |

The `backend` client additionally carries `allowed_resources =
operator-service` and the scope `operator:invoke`, so the backend can obtain
its service token for the operator hop (TASK-34.7.5.7). The audience is
granted by the bootstrap job; the scope is declared in `clients.json.tpl`.

The WebUI has no separate public client; the static WebUI is served by nginx
and the confidential `frontend` client performs the login. The collector is a
resource server (audience `otlp-collector`), not an OIDC client. The
`cleanup-job` client has no role, no `sub` and no admin API key, so it cannot
write the user assignment.

## TLS

The IdP serves HTTPS on port 8443 inside `calc-net`; there is no plain HTTP
listener. `scripts/idp-tls-init.sh` issues a 24 h leaf (SAN `idp` and
`localhost`) from the development step-ca with the admin provisioner and
writes it to `secrets/idp/tls/` (leaf plus intermediate, private key mode
0600). The directory is mounted read-only at `/app/tls`. The nginx upstream
verifies it against the step-ca root (`proxy_ssl_name idp`).

The script is idempotent: a certificate with more than one hour left is
kept. Because the leaf lives 24 h, re-run the script daily or when it
expires; the WebUI renewal daemon only renews the WebUI certificate.
Prerequisite: the step-ca container is healthy and `calc-net` exists.

## Trusted-proxy pool assumption

`TRUSTED_PROXIES` in `podman-compose.yml` (service `idp`) is
`10.89.0.0/16`. This assumes the rootless-Podman default pool
`10.89.0.0/16`, from which each Compose project receives one `/24` for
`calc-net`; there is deliberately no pinned subnet. Verify on the host
(one network exists per Compose project/worktree; find `<project>` via
the first command):

```bash
podman network ls | grep calc-net
podman network inspect <project>_calc-net --format '{{range .Subnets}}{{println .Subnet}}{{end}}'
```

If the pool differs, adjust together: `TRUSTED_PROXIES` in
`podman-compose.yml`, the expected value in
`tests/unit/trusted-proxies-config.bats`, and the comments in
`podman-compose.yml`, `config/idp/rauthy.cfg` and the header of
`tests/unit/trusted-proxies-config.bats`. Otherwise nginx does not
count as a trusted proxy: Rauthy ignores `X-Forwarded-For`, clients
appear under the nginx address, and client-IP-based rate limiting and
audit break. That address is not spoofable from outside the trusted
pool; every peer inside `calc-net` counts as trusted by design.

## Bootstrap job (TASK-34.7.3.2)

`idp-bootstrap` is a one-shot compose service (`scripts/idp-bootstrap.py`,
pinned `python:3.12-slim` by digest). It authenticates with the static admin
API key, sets `allowed_resources` of the `frontend` client to `backend` and
`otlp-collector` and of the `backend` client to `operator-service`
idempotently, and writes into the `idp-bootstrap-data` volume, which
`frontend` and `backend` mount read-only at `/run/bootstrap`:

- `retention-admin-sub.properties` - `marker`, `generation` and
  `retention.admin.sub`. The generation grows when the admin sub changes
  (admin account re-created).
- `jms-hmac-slots.properties` - `marker`, `generation`, `jms.hmac.current`
  and `jms.hmac.next`, each a base64 32-byte key (256 bit). With
  `JMS_HMAC_ROTATE=true` the job shifts `next` to `current` and generates a
  new `next`.
- `idp-bootstrap.ok` - readiness marker, written only after a successful run.

The admin API key is declared in the bootstrap (Rauthy generates its value)
and extracted once into `secrets/idp/bootstrap-job.conf`:

```bash
scripts/idp-admin-key.sh   # after the IdP is healthy
```

## Start gating and retry

The job depends on the IdP with `service_healthy`. The pinned podman-compose
1.6.0 waits for a one-shot dependency but starts dependents even when it
exited non-zero, so `service_completed_successfully` alone is not fail-closed.
`idp-bootstrap-gate` therefore becomes healthy only when the readiness marker
exists (`scripts/idp-bootstrap-gate.py`), and the Java workloads depend on the
gate with `service_healthy`. A failed bootstrap leaves the gate unhealthy and
the dependents unstarted.

Transient failures (connection error, HTTP 5xx, 429) retry at most 12 times
with 2 s doubling backoff capped at 30 s. Permanent failures (HTTP 4xx, admin
user missing) fail on the first attempt. The last log line is
`idp-bootstrap stage=... result=... code=...` without any credential value.

## Observed deviations (reported, not silently resolved)

- **Scope name:** Rauthy rejects a dot in scope names
  (`^[a-zA-Z0-9-_/,:*\s]{2,64}$`), so `operator:invoke` is used instead of the
  design value `operator.invoke`. The Java operator services and the
  documentation must use the same value.
- **Refresh-token expiry:** Rauthy 0.38.3 has no per-client refresh lifetime.
  The global `[lifetimes] refresh_token_lifetime = 3600` applies, but the
  stored refresh-token expiry was observed as access lifetime plus refresh
  lifetime (7200 s), rolling on every rotation. The 8 h absolute bound is
  `[lifetimes] session_lifetime = 28800`; its enforcement on browser sessions
  is proven in TASK-34.7.6.1.
- **Healthcheck:** the pinned image is distroless and ships no HTTP client.
  The compose healthcheck therefore runs `rauthy validate-config` with the
  shipped binary; HTTP readiness is proven by the gated bootstrap job
  (TASK-34.7.3.2).
- **Refresh token `nbf`:** a freshly issued refresh token carries a
  not-before time, so an immediate refresh is refused ("Token is not valid
  yet"). The half-life refresh of the frontend stays inside this rule.
- **Admin lookup:** the Rauthy Admin API does not expose
  `preferred_username`, so the job identifies the fixed admin account by its
  bootstrap e-mail `admin@example.com` (`IDP_ADMIN_EMAIL` overrides it) and
  writes its user id as the sub.

## Reset of the IdP data volume (TASK-58)

The IdP state is declarative and can be rebuilt. A reset removes **only** the
volume `idp-data` of the `idp` service. The H2 calculation database
(`h2-data`) and every other volume stay untouched; verify the name against
`podman-compose.yml` before removing it.

```bash
# 1. stop and remove only the IdP container (dependents are not running)
podman rm -f task-34-authentication_idp_1
# 2. remove only the IdP data volume
podman volume rm task-34-authentication_idp-data
# 3. do not reuse the old operator files: idp-init.sh keeps an existing
#    operator.conf, so move them away first
mkdir -p .tmp/idp-pre-reset && mv secrets/idp/operator.conf \
  secrets/idp/bootstrap-job.conf secrets/idp/frontend.conf \
  secrets/idp/backend.conf secrets/idp/cleanup.conf \
  secrets/idp/bootstrap .tmp/idp-pre-reset/
# 4. generate fresh operator material and bootstrap templates
scripts/idp-init.sh
# 5. start the IdP, extract the admin API key, run the bootstrap
podman-compose up -d idp
bash scripts/idp-admin-key.sh
podman-compose up idp-bootstrap
# 6. write the backend client secret from Rauthy (value is never printed)
backend_client_value=$(
  podman exec task-34-authentication_idp_1 /app/rauthy bootstrap get \
    -c /app/config/rauthy.cfg --format env --kind client \
    --id backend --field secret \
    | sed -n 's/^[^=]*=//p'
)
(umask 077; printf 'IDP_BACKEND_CLIENT_SECRET=%s\n' "$backend_client_value" \
  > secrets/idp/backend.conf)
```

Verification: the Admin API answers `GET /auth/v1/clients` with HTTP 200, the
`frontend` client lists `backend` and `otlp-collector` as
`allowed_resources`, the `backend` client lists `operator-service`, and a
`client_credentials` token for `backend` (optionally with
`resource=operator-service`) returns HTTP 200.

The `bootstrap.secrets.enc` in the new volume has a TTL. Extract the admin API
key and the client secret while it is fresh. Do not start `idp-bootstrap-gate`
before the new bootstrap ran: the readiness marker in the untouched
`idp-bootstrap-data` volume may still be the old one.

## Client credential rotation (TASK-34.7.5.7)

The backend client credential is rotated through the declarative bootstrap; the
value never enters the repository (I7).

1. Generate a new 64-character alphanumeric value.
2. In the rendered `secrets/idp/bootstrap/clients.json`, set the `backend`
   client entry to `{"Plain": "<new value>"}`.
3. Restart the IdP. The startup reconcile updates the client; the log shows
   `Reconciled clients: 0 created, 1 updated.`
4. Write the new value to `secrets/idp/backend.conf`
   (`IDP_BACKEND_CLIENT_SECRET`).
5. Run `scripts/idp-init.sh` to restore `clients.json` to `"generate"`. A later
   reconcile keeps the existing value.
6. Restart the backend workloads so they read the new entry.

Verify: a `client_credentials` request for `backend` with
`resource=operator-service` returns HTTP 200, `aud` contains
`operator-service` and the scope is `operator:invoke`; an operator call
returns HTTP 200. A token minted with the previous value returns HTTP 401.
