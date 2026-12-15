# ADR-015: Mutual TLS between services

## Date and author

- **Date:** 2026-12-14
- **Author:** governance

## Task ID

`TASK-34.7.20`

## Status

`accepted`

## Context

M4 requires every component to authenticate (ADR-011, ADR-012).
The token layer of ADR-012 proves a workload's identity towards
the next service, but the internal service-to-service hops
themselves carry no transport-level peer authentication: between
the WebUI (nginx) and the frontend, between the frontend and the
backend (SOAP), and between the backend and the operator
services, a caller is trusted by network reachability alone.
The human decided on 2026-12-14 (TASK-34.7.20) to add mutual TLS
(mTLS) for these internal hops.

An analysis of the current stack (`scripts/mtls-init.sh`,
`scripts/compose-up.sh`) established the facts this decision
rests on: the existing development step-ca (ADR-011) already
issues the certificates, one leaf per workload with the service
name as SAN and CN; the leaves live 24 hours; and the JVM
services do not renew a loaded certificate themselves, so a
renewal needs a restart to take effect.

## Decision

Mutual TLS applies between the internal workloads:

- WebUI (nginx) to frontend — implemented: nginx proxies
  `https://frontend:8080`
  (`services/webui/frontend-proxy.conf`), verifies the frontend
  leaf against the step-ca trust anchor and presents the WebUI
  leaf as its client certificate; the frontend serves HTTPS
  with `client-auth: need`
  (`frontend/src/main/resources/application-mtls.yml`). The
  nginx leaf and key are written by the renewal daemon, not by
  `scripts/mtls-init.sh` (which issues no webui leaf);
- frontend to backend (SOAP),
- backend to the operator services (`operator-*`).

Certificates come from the existing development step-ca
(ADR-011): one leaf per workload, with the service name as SAN
(and CN). The truststore contains only the step-ca root, so
client authentication accepts certificates of this CA and no
other trust anchor. For the frontend-to-backend and
backend-to-operator hops, issuance runs through
`scripts/mtls-init.sh`; the leaves live under
`secrets/mtls/<service>/` (gitignored operator material,
invariant I7) and are issued daily or on `up` by
`scripts/compose-up.sh`.

mTLS at CA level authenticates "some certificate of this CA",
not a specific workload. Which workload a caller is remains
the task of the token layer: each workload keeps its own OIDC
client, audience and scope (ADR-012). mTLS supplements that
layer; it does not replace it, and a peer certificate alone
never establishes a user or workload identity.

The following hops are deliberately not covered by mTLS. This
is a documented trust assumption, not an oversight: all
workloads run on the isolated `calc-net` compose network, which
is not published outside the stack.

- Services to the IdP: server TLS against the step-ca trust
  anchor plus the OAuth client secret. mTLS client
  authentication towards Rauthy is not proven and is therefore
  not claimed.
- OTLP export to the collector: plain HTTP, authenticated by
  the OIDC audience check of ADR-014.
- H2 database: no client-certificate support; the database is
  reachable only inside `calc-net`.
- Artemis broker: broker credentials plus the HMAC of the JMS
  reply hop (ADR-012 exception F7/H4).

Management ports stay HTTP on purpose: they expose only the
status-only `health` endpoint, are not routed by nginx and are
not published by compose (see `docs/security.md` section 5).

## Consequences

- Positive: the internal workload hops authenticate the peer
  at transport level before any application payload flows,
  including the nginx-to-frontend hop; a process without a
  step-ca leaf cannot join them.
- Positive: one CA, one leaf per workload and one trust anchor
  (the step-ca root) keep the arrangement reproducible in
  compose, consistent with ADR-011.
- Negative: rotation is a hard operational constraint. The
  leaves live 24 hours and the JVM services do not renew them
  themselves, so `scripts/mtls-init.sh` must run again (daily
  or on `up`), and the JVM services must be restarted after a
  renewal to load the new leaf; a running process keeps the
  certificate it loaded at start.
- Negative: there is no CRL and no OCSP. The short 24-hour
  lifetime is the countermeasure: a compromised leaf stops
  being accepted at expiry at the latest, and early revocation
  is not available.
- Negative: the truststore scope stays limited to the step-ca
  root for client authentication. It must not silently grow
  further anchors, or the CA-level statement above weakens.
- Risks: if the daily renewal or the restart is missed, the
  hops fail at leaf expiry instead of degrading silently; the
  renewal on `up` (scripts/compose-up.sh) is the safeguard.
- Risks: the uncovered hops rest on the `calc-net` isolation
  assumption. If the network ceases to be isolated, this
  decision must be revisited for the IdP, OTLP, H2 and Artemis
  hops rather than silently carried over.

## Alternatives

- No mTLS; rely on the token layer and network reachability
  alone — rejected, because the human decided on transport-level
  peer authentication for the internal workload hops
  (TASK-34.7.20).
- mTLS on every hop, including IdP, OTLP, H2 and Artemis —
  rejected for now and recorded as a documented trust
  assumption instead, because Rauthy mTLS client authentication
  is not proven, H2 has no client-certificate support, and the
  OTLP and Artemis hops already carry OIDC audience resp.
  broker-credential plus HMAC authentication.
- A separate CA for service-to-service mTLS — rejected,
  because the existing development step-ca (ADR-011) already
  provides the trust anchor and its leaves; a second CA would
  add a second trust anchor without a proven benefit.
- mTLS as a replacement for the token layer — rejected,
  because a CA-level certificate does not identify a workload
  or a user; workload identity remains with ADR-012.

## References

- TASK-34.7.20 — human decision of 2026-12-14 for mutual TLS
  between the internal services, and the analysis behind it
- `scripts/mtls-init.sh` — leaf issuance from the development
  step-ca, one leaf per workload (SAN = service name), 24-hour
  profile, `secrets/mtls/<service>/` layout, restart hint for
  the JVM services
- `scripts/compose-up.sh` — renewal of the mTLS leaves on `up`
- `services/webui/frontend-proxy.conf` and
  `frontend/src/main/resources/application-mtls.yml` — nginx to
  frontend mTLS proxy and the frontend TLS listener
  (`client-auth: need`)
- [ADR-011](ADR-011-step-ca-tls-termination.md) — step-ca as
  the development CA and TLS terminator arrangement
- [ADR-012](ADR-012-token-propagation-service-to-service.md)
  — token layer carries workload identity; JMS broker
  credentials plus HMAC exception (F7/H4)
- [ADR-014](ADR-014-authenticated-otlp-endpoint.md) — OTLP
  endpoint authenticated by OIDC audience
- [security.md](../security.md) section 5 — operator
  environment of the compose stack, management ports
- Triggering task: TASK-34.7.20
