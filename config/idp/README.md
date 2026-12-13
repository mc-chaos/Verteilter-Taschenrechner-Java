# IdP configuration (Rauthy 0.38.3)

The identity provider is pinned in [ADR-010](../../docs/adr/ADR-010-rauthy-as-identity-provider.md).
This directory holds the versioned configuration; it contains no secret
values (invariant I7).

## Files

- `rauthy.cfg` - server configuration: plain HTTP on 8080 inside `calc-net`,
  public URL `localhost:8443`, proxy mode, WebAuthn origin, and the section 2
  lifetimes of the fine concept.
- `bootstrap/*.json.tpl` - declarative bootstrap templates for roles, groups,
  scopes, users and clients. Placeholders are replaced at runtime.

## Operator material (unversioned, I7)

`scripts/idp-init.sh` writes:

- `secrets/idp/operator.conf` - encryption key, Raft/API secrets and the
  bootstrap user passwords. It is passed to the container through `env_file`.
- `secrets/idp/bootstrap/*.json` - the rendered bootstrap files, mounted
  read-only at `/app/bootstrap`.

Both paths are gitignored and excluded from every build context by
`.containerignore`. Client secrets are not written by the script: Rauthy
generates them (`"secret": "generate"`) and stores them encrypted in the
`idp-data` volume; provisioning them to the workloads is TASK-34.7.3.2.

## Clients (design section 5)

| Client | Flow | Audience | Scope | Access token |
|--------|------|----------|-------|--------------|
| `frontend` | authorization_code, refresh_token, PKCE S256 enforced | `frontend` | `openid profile` | 3600 s |
| `backend` | client_credentials | `backend` | none | 300 s |
| `operator-service` | client_credentials | `operator-service` | `operator:invoke` | 300 s |
| `cleanup-job` | client_credentials | `cleanup-job` | none | 300 s |

The WebUI has no separate public client; the static WebUI is served by nginx
and the confidential `frontend` client performs the login. The collector is a
resource server (audience `otlp-collector`), not an OIDC client. The
`cleanup-job` client has no role, no `sub` and no admin API key, so it cannot
write the user assignment.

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
