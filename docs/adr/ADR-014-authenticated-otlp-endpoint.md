# ADR-014: Authenticated OTLP endpoint

## Date and author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.4.5`

## Status

`accepted`

This ADR supersedes ADR-006. The status change of ADR-006 is
recorded separately by the lane maintaining the ADR index.

## Context

M4 requires every component to authenticate, including the OTLP
endpoint. ADR-006 kept `/otlp/` unauthenticated as an accepted risk
for a local single-user demo. That basis no longer applies.

The browser sends spans over the path `/otlp/` through nginx to the
collector. Without protection, anyone able to reach that path could
submit telemetry. With protection, telemetry without a valid token
must not break calculation or become visible to the user.

## Decision

The collector protects incoming OTLP requests with the
authentication extension `oidcauthextension` (component id `oidc`)
from the Contrib distribution, version 0.167.0. The extension
verifies requests against the JWKS of the IdP.

The extension is not part of the currently pinned core image
`otel/opentelemetry-collector:0.167.0`. The collector image
therefore switches to the Contrib distribution in version 0.167.0.

The OTLP token is separate from the API access token. It has its
own audience (`otlp-collector` in the spike, see TASK-34.4.7) and a
short lifetime. The endpoint is machine-to-machine communication
and carries no client scope: a valid token for the endpoint's own
audience is required, and no scope is assigned or enforced. It is
never the API access token. This follows invariant I5 in
`docs/concept-authentication.md`, as amended for this endpoint.

Telemetry sent without a valid token is silently dropped. The
calculation continues unchanged and the user notices nothing.

nginx remains the only entry point. It passes the `Authorization`
header to the collector unchanged, as proven by the spike through
nginx.

For tests, the collector metric `otelcol_receiver_accepted_spans`
is the proof quantity. A test asserts a delta of 0 after an export
with an invalid token and a delta of plus 1 after an export with a
valid token, in line with conditions G3 and C7 of TASK-34.4.5.

## Consequences

- Positive: the endpoint is protected; invalid telemetry never
  reaches the pipeline (the spike observed HTTP 401).
- Positive: a telemetry gap becomes measurable in tests through
  the accepted-spans metric, and calculation does not depend on
  telemetry delivery.
- Negative: switching to the Contrib image widens the attack
  surface and the update and maintenance burden compared with the
  pinned core image.
- Negative: per the spike, the extension checks the audience but
  no scope. That matches this decision: the endpoint is
  machine-to-machine communication, a valid token for its own
  audience is required, and no scope is assigned or enforced.
- Negative (TASK-59, option (c), decided by the human): in
  version 0.167.0 the extension (go-oidc) checks no token
  type either, so an `id_token` is not rejected at this
  endpoint through `typ: at+jwt` enforcement. It is rejected
  because it does not carry the endpoint's own audience
  `otlp-collector`, which only the minted OTLP token carries;
  the collector checks signature, issuer, audience, and
  expiry.
- Risks: without a valid token a silent telemetry gap arises. It
  is visible only through metrics, not through any user-facing
  signal, by design.

## Alternatives

- Reuse the API access token for telemetry — rejected, because
  I5 requires a separate audience, and a telemetry token must
  never be the API token.
- Basic Auth at the collector — rejected, because it would add a
  separate credential mechanism outside the IdP JWKS verification
  proven by the spike, instead of reusing the token path.
- mTLS between nginx and the collector — rejected, because it
  would authenticate the hop from nginx, not the bearer token
  presented by the browser, and would not replace the audience
  check at the collector.
- Disable browser telemetry — rejected, because observability is
  a project goal, as already recorded in ADR-006.

## References

- Spike evidence in TASK-34.4.7 (collector authentication against
  the IdP JWKS, including the audience check).
- `docs/concept-authentication.md`, invariants I5 and I6.
- `docs/adr/ADR-006-unauthenticated-otlp-endpoint.md` (superseded
  by this ADR).
- Triggering task: TASK-34.4.5.
