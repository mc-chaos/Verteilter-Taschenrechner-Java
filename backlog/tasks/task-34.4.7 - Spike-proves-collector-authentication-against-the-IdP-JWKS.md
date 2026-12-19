---
id: TASK-34.4.7
title: Spike proves collector authentication against the IdP JWKS
status: Done
assignee:
  - '@warden'
created_date: '2026-12-12 21:23'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.4
type: spike
ordinal: 72000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Spike per `docs/project-start.md` section 3: timeboxed; learning goal
instead of delivery goal. Spike code is NOT merged but discarded or
rewritten. Working area for throwaway artifacts is `.tmp/34.4.7/` in the
worktree; nothing there is committed. Evidence belongs as a comment on this
task and not as a file under `docs/`.

Scope: the spike answers how the OTLP collector authenticates requests
against the JWKS of the IdP. The spike clarifies which collector
authentication extension qualifies for this verification. The spike proves
how that extension is configured including the audience and scope check for
the OTLP token. The spike proves how tests show that telemetry without a
valid token was dropped without breaking calculation. The result feeds
condition G3 and condition C7 for TASK-34.4.5.

Out of scope: merging the spike collector configuration is out of scope.
Rolling out OTLP protection in the services belongs to story 34.7. How the
browser SDK obtains its token is out of scope and belongs to story 34.5.
Choosing the IdP is out of scope and belongs to TASK-34.4.1.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The spike identifies the collector authentication extension that verifies tokens against the IdP JWKS.
- [x] #2 The spike proves the extension configuration with a valid token and with an audience check and without a scope check because the OTLP endpoint uses machine-to-machine communication.
- [x] #3 The spike proves that telemetry without a valid token is silently dropped.
- [x] #4 The spike proves that calculation stays unaffected when telemetry is dropped.
- [x] #5 The spike records its answer as a short report comment with command and output as evidence and without merged spike code.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: warden
created: 2026-12-12 21:29
---
**Spike 34.4.7 - collector authentication against the IdP JWKS**

Question: how does the OTLP collector authenticate requests against the JWKS of the IdP, and does unauthenticated telemetry get dropped without breaking calculation?

**Procedure**
- Inspected the collector images already used by this project: `docker.io/otel/opentelemetry-collector:0.167.0` (core) and `docker.io/otel/opentelemetry-collector-contrib:latest` (reports 0.167.0).
- Ran a throwaway collector (contrib, host network, unique name `spike-34-4-collector`) with the `oidc` auth extension against a local JWKS/discovery endpoint (`http://localhost:8099/.well-known/openid-configuration` + `/jwks.json`, RS256, `kid: spike-key`).
- Minted RS256 tokens with PyJWT and sent OTLP/HTTP JSON spans (`calculate`, result 42) with and without a token.
- Put nginx (unprivileged 1.27.5) in front and repeated the requests through `/otlp/`.
- Cleanup: containers removed, JWKS process stopped, spike files removed with `git clean`. Host permission does not allow writes under `.tmp`, so throwaway files lived in `config/spike-34.4/` and were removed again; no versioned file changed and nothing was merged.

**Facts**
- `otel/opentelemetry-collector:0.167.0 components` shows no oidc/auth extension. `otel/opentelemetry-collector-contrib:0.167.0 components` shows:
  `- name: oidc` / `module: .../extension/oidcauthextension v0.167.0`.
- Working config:
  `receivers.otlp.protocols.http.auth.authenticator: oidc`
  `extensions.oidc.issuer_url: http://localhost:8099`
  `extensions.oidc.audience: otlp-collector`
- Valid token: OTLP export `200`, span `calculate` appears in the debug exporter.
- No token: `401 {"code":16, "message":"authentication didn't succeed"}`; collector log: `Authentication failed: missing or empty header`.
- Wrong audience: `401 ... oidc: expected audience "otlp-collector" got ["other-audience"]`.
- Expired token: `401 ... oidc: token is expired`.
- Tampered signature: `401 ... failed to verify signature`.
- Wrong scope (`other.scope`) with the correct audience: `200` - the extension does not check scope.
- Scope check in the collector: a `filterprocessor` condition using `auth.claims["scope"]` fails to parse in the span context ("segment auth ... is not a valid path nor a valid OTTL keyword for the span context") in 0.167.0.
- Metric `otelcol_receiver_accepted_spans{receiver="otlp",transport="http"}` (collector Prometheus endpoint :18888): before=3, after an unauthenticated export=3, after a valid export=4. `otelcol_receiver_refused_spans` stays 0 on auth failures and is therefore not a usable signal.
- Through nginx (`location /otlp/ { proxy_pass http://localhost:14318/; proxy_set_header Host $host; }`): valid token `200`, no token `401`. The Authorization header arrives unchanged.
- The calculation result (42) is printed in every case, including 401 exports.

**Answers**
1. Extension: `oidcauthextension` (component id `oidc`), shipped in the contrib distribution v0.167.0. It is not in the core image currently pinned in `podman-compose.yml`; use a pinned contrib image `0.167.0` or a custom ocb build.
2. Configuration as above. It verifies signature via JWKS, issuer, audience and expiry. Missing/invalid token -> HTTP 401 and the data never reaches the pipeline. Scope is NOT enforced by the extension; the OTLP client at the IdP must be restricted to the `telemetry.write` scope. Collector-side scope enforcement would need a custom extension (no OTTL auth context in 0.167.0).
3. Yes: telemetry without a valid token is dropped (401, no span), while the calculation continues unchanged.
4. Checkable quantity: `otelcol_receiver_accepted_spans{receiver="otlp",transport="http"}` read from the collector metrics endpoint. A test asserts delta 0 after an invalid-token export and +1 after a valid one, together with the exporter's HTTP 401 and the calculation response 200/42. Do not use `otelcol_receiver_refused_spans`.
5. Yes: nginx remains the sole entry point (collector binds localhost only) and forwards Authorization unchanged; proven by 200/401 through nginx.

**Recommendation for the ADR replacing ADR-006**
Protect `/otlp/` with `oidcauthextension` against the IdP JWKS, dedicated audience `otlp-collector`, short-lived token, scope `telemetry.write` enforced at the IdP. Pin the contrib collector image (0.167.0) or build a custom collector. Keep nginx as sole entry point. Invalid telemetry is silently dropped while calculation continues. Observability tests assert the accepted-spans delta and the absence of the span, not the refused-spans metric.
---
<!-- COMMENTS:END -->
