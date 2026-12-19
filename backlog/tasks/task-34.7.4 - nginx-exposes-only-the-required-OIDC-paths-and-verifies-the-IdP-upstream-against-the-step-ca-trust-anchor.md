---
id: TASK-34.7.4
title: >-
  nginx exposes only the required OIDC paths and verifies the IdP upstream
  against the step-ca trust anchor
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:10'
updated_date: '2026-12-13 21:44'
labels: []
milestone: m-4
dependencies:
  - TASK-34.7.2
  - TASK-34.7.1
  - TASK-34.7.3.1
parent_task_id: TASK-34.7
type: feature
ordinal: 56000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Scope: add an IdP location block in `services/webui/nginx.conf` that forwards only the needed OIDC paths (discovery and authorize and token and JWKS and userinfo and end-session) and answers IdP admin paths with 403 or 404; verify the upstream certificate against the step-ca trust anchor instead of disabling verification.

Out of scope: the IdP container and bootstrap (TASK-34.7.3); the WebUI login flow (TASK-34.7.6).

Order: after TASK-34.7.2 (nginx TLS entry point) and after TASK-34.7.3.1 (running IdP required to prove AC1 reachability through nginx).

Dependencies: TASK-34.7.2 (nginx TLS entry point). TASK-34.7.1 (step-ca trust anchor for upstream verification). TASK-34.7.3.1 (IdP running so discovery/authorize/token/JWKS/userinfo/end-session are reachable for the AC1 proof).

Executing role: smith.

Write area: services/webui/ (nginx config only; no Java code).

Proof: AC1-AC3. Discovery/authorize/token/JWKS/userinfo/end-session reachable through nginx (AC1); IdP admin paths rejected by nginx (AC2); upstream verified against step-ca trust anchor and proxy_ssl_verify not disabled (AC3). Evidence: HTTP probes recorded in the task.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 Discovery and authorize and token and JWKS and userinfo and end-session are reachable through nginx under the public issuer URL.
- [x] #2 Requests to IdP admin paths are rejected by nginx and never reach the IdP.
- [x] #3 The IdP upstream is verified against the step-ca trust anchor and proxy_ssl_verify is not disabled.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-13 21:35
---
Implementation in worktree M4/task-34-authentication, not committed (host permission). Changed: services/webui/nginx.conf, services/webui/idp-proxy.conf (new), services/webui/Containerfile.

Scope: /auth/v1/ is now the IdP entry. Forwarded are only the discovery document, oidc/authorize, oidc/token, oidc/certs, oidc/userinfo, oidc/logout and the login/logout UI they need (/auth/v1/, /auth/v1/_app/, /auth/v1/theme/). Admin API prefixes (/auth/v1/users, clients, roles, groups, scopes, sessions, api_keys, blacklist, events, encryption, webauthn, health) answer 403 from nginx; every other /auth/ path answers 404. The upstream is https://idp:8443 with proxy_ssl_verify on, proxy_ssl_trusted_certificate /run/secrets/stepca-root.crt, proxy_ssl_name idp; proxy_ssl_verify is never off.

Proof, commands with exit status:
- nginx -t (nginx:1.27.5-alpine, delivered config): exit 0, syntax ok.
- nginx -t inside the built webui image (nginx -T shows proxy_ssl_verify on and the step-ca anchor): exit 0.
- curl --cacert step-ca root https://localhost:8443/auth/v1/users -> HTTP 403 (nginx), exit 0; /auth/v1/clients -> 403; /auth/v1/oidc/introspect -> 404. Admin paths never reach the IdP.
- curl --cacert root https://localhost:8443/auth/v1/.well-known/openid-configuration -> HTTP 502, exit 0; JWKS /auth/v1/oidc/certs -> 502. nginx log: connect() failed (111: Connection refused) on upstream https://idp:8443.
- IdP TLS probe from calc-net: wget https://idp:8443 with and without certificate check -> connection refused (exit 1). The IdP has no TLS listener.
- Negative proof of verification (scratch TLS server with a self-signed cert, same directives): verify on -> 502, nginx log 'upstream SSL certificate verify error: (18:self-signed certificate)'; verify-off control -> HTTP 200. Verification is effective.

AC1 open: Rauthy serves plain HTTP only (config/idp/rauthy.cfg: port_http = 8080, scheme = 'http'; log 'listening on 0.0.0.0:8080'), so discovery/authorize/token/JWKS/userinfo/end-session through nginx are 502. Rauthy must serve TLS on 8443 with a step-ca certificate (warden: config/idp/rauthy.cfg, certificate mount, podman-compose.yml; TASK-34.7.3.1).
AC3 open: the config verifies the upstream against the step-ca anchor and does not disable verification, but the runtime proof against the real IdP is impossible until AC1's IdP TLS exists.
AC2 checked: admin paths are rejected by nginx (403) and never proxied.

Task stays In Progress.
---

author: smith
created: 2026-12-13 21:44
---
Re-checked after the warden lane moved Rauthy to TLS 8443 with a step-ca certificate (SAN idp/localhost). Same worktree changes (services/webui/nginx.conf, idp-proxy.conf, Containerfile); not committed (host permission).

Proof, commands with exit status (nginx:1.27.5-alpine webui image, step-ca and idp from the worktree compose):
- nginx -t inside the running container: exit 0, syntax ok.
- curl --cacert step-ca root https://localhost:8443/auth/v1/.well-known/openid-configuration: HTTP 200, issuer https://localhost:8443/auth/v1/.
- JWKS /auth/v1/oidc/certs: HTTP 200, 4 keys.
- authorize (valid client and PKCE params): HTTP 200 (login page).
- token (POST): reached Rauthy, application-level 404 for an unknown client (JSON body), not an nginx response.
- userinfo: HTTP 401; end-session: HTTP 302.
- Admin paths /auth/v1/users, clients, roles, groups, scopes, sessions, api_keys: HTTP 403 from nginx.
- Non-exposed paths oidc/introspect, oidc/device, oidc/token/revoke, password_reset: HTTP 404.
- Traversal: authorize/%2e%2e/users -> 404; _app/%2e%2e/users -> 403; authorize/../users -> 404.
- Effective config (nginx -T): proxy_ssl_verify on; proxy_ssl_trusted_certificate /run/secrets/stepca-root.crt; proxy_ssl_name idp. No upstream SSL error in the log.
- Negative proof: scratch TLS server with a self-signed cert, same directives -> HTTP 502, log 'upstream SSL certificate verify error: (18:self-signed certificate)'.

AC1, AC2 and AC3 are checked. Task Done.
---
<!-- COMMENTS:END -->
