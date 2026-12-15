# ADR-011: TLS termination with step-ca

## Date and author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.4.2`

## Status

`accepted`

## Context

M4 requires every component to authenticate. The WebUI runs in the
browser, OIDC requires a secure context, and `Secure` cookies are
effective only over HTTPS. There is no public domain; everything
runs locally in compose. A certificate and trust arrangement is
therefore needed that works locally and reproducibly, without a
public CA.

The spike demonstrated operation behind nginx with a throwaway
certificate; the step-ca path itself is not part of the spike and
belongs to story 34.7 (concept-authentication.md, section 4).
Invariants I6 and I8 bind this decision: the IdP upstream is
verified against the step-ca trust anchor instead of disabling
verification, and certificate verification must not be disabled
globally in browser tests.

## Decision

step-ca (smallstep) runs as its own container. Certificates are
issued by a JWK provisioner, without ACME. Leaf certificates are
short-lived, about 24 hours. Renewal runs inside the WebUI
container via:

`step ca renew --daemon --exec "nginx -s reload"`

nginx remains the TLS terminator. The entry point is port 8443
instead of 443, because `cap_drop: ALL` without
`NET_BIND_SERVICE` forbids binding below 1024.

The dev CA is the trust anchor for browser tests, scripts, and
the upstream verification of the IdP. Renewal must trigger the
nginx reload: nginx caches certificates since 1.27.2, so without
a reload it silently serves an expired certificate.

## Consequences

- Positive: no public CA is needed; the setup is reproducible
  in compose.
- Positive: the short certificate lifetime of about 24 hours
  limits the exposure of a compromised key.
- Positive: nginx stays the TLS terminator, and the dev CA
  provides one trust anchor for tests, scripts, and the IdP
  upstream check.
- Negative: renewal is needed every 24 hours; without the
  reload, nginx serves an expired certificate.
- Negative: step-ca is an additional runtime dependency.
- Negative: the trust anchor must be wired into tests and
  scripts without disabling certificate verification globally.
- Negative: port 8443 must appear consistently in documentation,
  scripts, and tests.
- Risks: if renewal or the reload stops, the demo silently runs
  on an expired certificate; expiry must stay visible.

## Alternatives

- mkcert with a local trust store — rejected, because it relies
  on a locally installed root instead of a dedicated CA container
  that is reproducible in compose.
- ACME with a public or internal CA — rejected, because there
  is no public domain and everything runs locally; ACME is out
  of scope for this decision.
- Self-signed certificates — rejected, because they provide no
  trust anchor for the verified upstream and chain checks
  required by invariants I6 and I8.
- Caddy as TLS terminator — rejected, because nginx remains
  the TLS terminator and the spike already demonstrated
  operation behind nginx.

## References

- [concept-authentication.md](../concept-authentication.md) —
  TLS decision in section 3, spike findings in section 4, and
  invariants I6 and I8 in section 8
- [PDR-001](../pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — multi-user operation with the IdP login page as the login,
  and production deployment beyond the local compose stack
  explicitly out of scope
- TASK-34.4.2 — this triggering task
