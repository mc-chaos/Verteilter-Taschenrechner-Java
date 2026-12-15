# ADR-010: Rauthy as identity provider

## Date and author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.4.1`

## Status

`accepted`

## Context

M4 requires an identity provider that runs in compose. Real
multi-user operation is required: two groups, `admin` and `user`,
and three users, `admin`, `user1` and `user2`. The login page of
the identity provider is the sign-in page; the WebUI has no login
form of its own (concept-authentication.md, section 2; PDR-001,
decided item 4). Every component must authenticate, including
service-to-service traffic.

The neighbouring decisions impose hard conditions on the choice.
ADR-012 requires a token exchange at the frontend that preserves
the user's `sub` claim and carries the backend as audience, so
that the backend can enforce `owner = sub` (invariant I1). Each
workload needs its own client with its own audience and the
smallest scope (invariant I3), and receiving services must check
`iss`, `exp`, their own `aud` and `typ: at+jwt`, and must never
accept an `id_token` as a bearer token (invariant I2). The spike
TASK-34.4.6 proved that RS256 per client lets Spring Security
7.2 verify tokens without a custom decoder. Invariant I6
requires the identity provider to be operable behind nginx, with
only the required OIDC paths exposed. Invariant I7 requires
bootstrap secrets to come from environment variables or
unversioned, read-only mounted files, never from the repository
or the image. PDR-001 also decides RP-initiated logout and
silent refresh until the identity provider session ends.

## Decision

Rauthy `ghcr.io/sebadob/rauthy:0.38.3` is the identity provider
for M4. It runs locally in compose, and its login page is the
sign-in page.

The spike evidence supports this choice. TASK-34.1.1.3 and
TASK-34.1.1.4 proved a signed JWT access token carrying a
`roles` claim and a `sub` claim, with `admin` mapped to the
admin role and `user1` and `user2` to the user role.
`client_credentials` is advertised in discovery, and its token
is verifiable offline via JWKS; such a token has no `sub` claim
and identifies a client, not a user. RP-initiated logout is
advertised and the logout round trip back to the application
was proven. Operation behind nginx was demonstrated with a
throwaway certificate; the step-ca path belongs to story 34.7.

TASK-34.4.8 proved the token exchange required by ADR-012: the
exchanged token preserves the original user's `sub` claim,
carries the backend in its audience, has header `typ: at+jwt`,
and is verifiable offline via JWKS while the identity provider
is stopped. The exchange in the spike does not by itself
guarantee a `sub`: exchanging a service token without `sub`
kept `sub` absent, so user read paths must reject a missing
`sub` explicitly.

TASK-34.4.6 proved that Rauthy can issue RS256 per client and
that Spring Security 7.2 verifies such tokens without a custom
decoder, provided `typ=at+jwt`, `iss`, `exp` and `aud` are
checked explicitly; an `id_token` is then rejected as a bearer
token. Offline verification via cached JWKS also worked while
the identity provider was stopped. EdDSA needs a custom
decoder, so RS256 per client is chosen for the Java services.

## Consequences

- Positive: the hard conditions from ADR-012, ADR-013,
  ADR-014 and invariants I1, I2, I3 and I6 are covered by spike
  evidence for this provider and version: preserved `sub` in
  the exchange, `roles` in the access token, offline JWKS
  verification, RP-initiated logout, and operation behind
  nginx.
- Positive: the identity provider runs locally in compose, so
  M4 has no external dependency and needs no external
  credentials in the repository.
- Negative: version 0.38.3 is pinned and must be maintained;
  the 0.x maturity carries a risk of breaking changes
  (concept-authentication.md, section 4).
- Negative: the client bootstrap for the token exchange needs
  the field `allowed_resources`, which the declarative
  bootstrap JSON cannot set; only the admin API can set it.
  Without it, an exchange with an audience fails, and without
  an audience the exchanged token keeps the frontend audience
  (TASK-34.4.8). This touches secret handling under invariant
  I7: access to that admin API must not be operated with
  credentials that lie in the repository.
- Negative: the proven exchange used a confidential frontend
  client, whose secret must be protected under invariant I7.
- Negative: the identity provider is an additional runtime
  dependency with its own data holding.
- Risks: the evidence comes from spikes on a local stack and
  must be re-checked during implementation, as PDR-001
  records for the proven token facts.
- Risks: if the admin API is reachable with credentials from
  the repository, the bootstrap secret handling of invariant
  I7 is violated; the admin paths must also stay blocked
  behind nginx under invariant I6.

## Alternatives

- Keycloak in dev mode — rejected, because the comparison
  rests on desk research only and was not spiked: embedded H2,
  realm import, roles in the access token, standard-compliant
  `client_credentials`, RP logout and HTTP allowed in dev mode
  spoke for it, but its memory footprint is substantially
  larger, and the hard conditions above are spike-proven for
  Rauthy instead.
- Kanidm — rejected and outdated, because the human switched
  the spike candidate from Kanidm to Rauthy and the Kanidm
  spikes TASK-34.1.1.1 and TASK-34.1.1.2 were superseded
  without an end-to-end result. The concept also records that
  Kanidm carries roles only in `id_token` and `userinfo`, not
  in the access token, returns an opaque token for
  `client_credentials` that is not listed in discovery, and
  has no RP-initiated logout.
- A self-built identity provider — rejected, because security
  and protocol correctness must not be built anew in M4.
- An externally hosted identity provider — rejected, because
  M4 requires the identity provider to run in compose, and
  external credentials must not enter the repository
  (invariant I7).

## References

- [concept-authentication.md](../concept-authentication.md) —
  decided scope in section 2, candidates and spike questions
  in section 4, and invariants I1, I2, I3, I4, I6 and I7 in
  section 8
- [PDR-001](../pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — roles and users, IdP login page as the login, RP-initiated
  logout and silent refresh in Q4, and the note that the
  proven token facts are to be re-checked
- [ADR-011](ADR-011-step-ca-tls-termination.md) — step-ca TLS
  termination by nginx and the HTTPS context
- [ADR-012](ADR-012-token-propagation-service-to-service.md) —
  token exchange with preserved `sub` and backend audience
- [ADR-013](ADR-013-session-storage.md) — session storage,
  RP-initiated logout and silent refresh
- [ADR-014](ADR-014-authenticated-otlp-endpoint.md) —
  authenticated OTLP endpoint with its own token
- TASK-34.1.1.3 — spike evidence on token format, `roles`
  claim, `client_credentials` and bootstrap
- TASK-34.1.1.4 — spike evidence on PKCE login, role mapping,
  offline validation and RP-initiated logout
- TASK-34.4.6 — spike evidence on RS256 per client, explicit
  `iss`, `exp`, `aud` and `typ` checks, and offline JWKS
  verification
- TASK-34.4.8 — spike evidence on token exchange with
  preserved `sub`, backend audience and `allowed_resources`
- Triggering task: TASK-34.4.1
