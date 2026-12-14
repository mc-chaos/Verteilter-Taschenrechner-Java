# ADR-012: Token propagation service-to-service

## Date and author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.4.3`

## Status

`accepted`

## Context

M4 requires every component to authenticate, including
service-to-service traffic. The chain runs from the browser
through the WebUI and the frontend to the backend, then over
SOAP and JMS to the operator services; in parallel, the browser
sends telemetry to the OTLP endpoint (ADR-014). A decision is
needed on which token each hop carries and how a workload
proves its identity to the next service.

The concept distinguishes token types. A user access token is a
JWT with `typ: at+jwt` and a `roles` claim, and it carries a
`sub` (TASK-34.1.1.3, TASK-34.1.1.4). An `id_token` proves the
sign-in to the client that requested it; per invariant I2 it
must never be accepted as a bearer token. A service token
obtained with `client_credentials` identifies a client, not a
user: the spike token carried no `sub` claim (TASK-34.1.1.4).
The OTLP token for browser telemetry is separate again, with
its own audience and scope, and is never the API access token
(invariant I5, ADR-014).

## Decision

Each workload receives its own OIDC client with its own
audience and the smallest scope that covers its calls
(invariant I3). Hops without a user reference carry the
calling workload's service token under that client's identity.
One client per workload is the mechanism of this ADR; it fixes
no client names, audience values or scope values, which remain
bootstrap and design detail for stories 34.5 and 34.7.

Service identity must not rely on the `azp` claim alone. In the
spike, the user token and the service token carried the same
`azp` value (`confidential-app`), so `azp` alone does not
separate a user from a service (TASK-34.1.1.3, TASK-34.1.1.4;
condition G1). Identity follows from the workload's own client,
its own audience and its scope instead. For each workload
client, `azp` is assigned to a role explicitly (invariant I3).
For service-to-service calls, the receiving service authorizes
by `azp` together with its own audience, not by `sub`
(TASK-34.4.6).

The user context reaches the backend through a token exchange
at the frontend. The frontend exchanges the signed-in user's
token for a token that carries the backend audience in
addition to its original audience and still carries the user's
`sub` claim unchanged. User identity is thus propagated as an
exchanged token, not as the unchanged original token. The
receiving service must require its own audience to be present
in that token and must not accept a token without it. The
backend enforces `owner = sub` from that exchanged token
(invariant I1) and applies the admin rules of PDR-001
server-side. Precision (finding F3): the admin read rule
is enforced in the component with the read paths, that is
the frontend. The backend uses `sub` exclusively for
attribution and has no admin operation. Carrying the original
audience alongside the backend audience is a precision of
invariant I3, not a
contradiction to it: each receiving workload still requires
its own audience.

Hops without a user reference — backend to the operator
services, the cleanup job and the OTLP endpoint — carry
service tokens. A service token without `sub` is rejected on
user read paths rather than silently treated as a user
context. End-user roles and users (`admin`, `user1`, `user2`)
remain distinct from service clients: a service client is a
workload, not an end user, and receives no end-user role
(condition C6). The cleanup job also gets its own client; per
I3 it has no write access to the user assignment, and per
PDR-001 it acts without a user context and never appears as an
author in a user's history.

Receiving services check `iss`, `exp`, their own `aud` and
`typ: at+jwt` (invariant I2), and never accept an `id_token` as
a bearer token. The spike in TASK-34.4.6 proved for the
candidate IdP: it can issue RS256 per client, and Spring
Security 7.2 verifies RS256 without a custom decoder, provided
`typ=at+jwt`, `iss`, `exp` and `aud` are checked explicitly.
EdDSA needs a custom decoder. This ADR does not settle how
that check is implemented in a Java service; that remains the
subject of the IdP decision in TASK-34.4.1.

Proven by TASK-34.4.8: the candidate IdP in the pinned version
performs the exchange as an RFC 8693 token exchange at the
`/oidc/token` endpoint. The exchanged token keeps the user's
`sub` unchanged, carries `typ=at+jwt` in its JOSE header and
is verifiable offline via JWKS. The exchange does not by
itself guarantee a `sub`: exchanging a service token keeps
`sub` absent, and the IdP refuses such a token at its userinfo
endpoint. The rejection of a token without `sub` on a user
read path of the product is not proven by this spike; it
remains implementation.

Exception for the JMS reply hop (finding F7, human decision
H4 of 2026-12-13): this hop is exempt from the rule that
hops without a user reference carry the calling workload's
service token. It carries broker credentials and a message
MAC, and no user token and no bearer token. The rule
remains unchanged for all other hops.

Two points stay open in this ADR and belong to the design in
story 34.5: how a token is physically carried on the SOAP hop
and on the JMS hop (the sources fix the token and the client,
not a header element or a message property), and the concrete
audience and scope assigned to each workload. Neither point
changes the decision above, but neither may be read as decided
by it.

## Consequences

- Positive: each hop authenticates a distinct workload, and a
  token issued for one audience proves no identity at another
  (invariants I2 and I3).
- Positive: the user context reaches the backend as an
  exchanged token carrying the backend audience in addition
  to its original audience, with the user's `sub` preserved.
  The backend can therefore enforce
  `owner = sub` on read paths (invariant I1) and attribute a
  calculation to its submitting user. Service tokens without
  `sub` are rejected on user read paths instead of being
  treated as a user context.
- Positive: the cleanup job acts under its own client and
  without a user context, so it never appears as an author in
  a user's history (PDR-001).
- Negative: configuration grows. Every workload needs its own
  client, audience and scope in the IdP bootstrap, and every
  client secret must be stored and protected (invariant I7:
  environment variables or unversioned, read-only mounted
  files; never in the repository or the image).
- Negative: rotation effort grows with the number of clients.
  Each workload client and its secret are maintained and
  rotated separately.
- Negative: the token exchange at the frontend is an
  additional dependency and an additional failure case in the
  frontend. If the exchange fails, the request must be
  rejected; falling back to a service token without a user
  context is not permitted.
- Negative: the exchange works only when `allowed_resources`
  is set on the client. The bootstrap path of the candidate
  IdP cannot set this field; only the admin API can. Without
  it, the IdP answers an exchange with HTTP 400 and
  `invalid_target`. The exchange is also available only to
  confidential clients. Client bootstrap therefore runs via
  the admin API, under the secrets rules of invariant I7; its
  concrete design belongs to story 34.5 and its implementation
  to story 34.7.
- Risks: a token exchange preserving `sub` is proven for the
  candidate IdP (TASK-34.4.8), but it remains a hard condition
  for the IdP choice in TASK-34.4.1. Another provider would
  have to prove the same capability.
- Risks: the `aud` and `typ` verification is proven for the
  candidate IdP (TASK-34.4.6), but it remains dependent on the
  IdP decision in TASK-34.4.1. For another provider, the
  proof would have to be obtained again.
- Risks: the carrier of a token on the SOAP and JMS hops is
  not yet fixed. If the design in story 34.5 cannot carry the
  tokens on those hops without changing their contracts, this
  decision must be revisited rather than silently replaced by
  a forwarded unchanged user token or by implicit internal
  trust.

## Alternatives

- One shared client for all workloads, distinguished only by
  `azp` — rejected, because the spike showed the same `azp`
  value on the user token and on the service token (condition
  G1), and invariant I3 requires a client per workload with
  its own audience and smallest scope.
- Forward the `id_token` as a bearer token over the service
  hops — rejected, because invariant I2 forbids accepting an
  `id_token` as a bearer token, and it would prove a user's
  sign-in instead of the calling workload's identity.
- No token propagation; implicit trust between the services —
  rejected, because the concept requires every component to
  authenticate, service-to-service traffic included, and
  invariant I3 assigns each workload its own client.
- Forward the user token to the backend — rejected by the
  human decision of 2026-12-12 in favour of the token exchange
  at the frontend. Lane reasoning, which the human may
  confirm: the unchanged user token would additionally have
  to carry the backend audience, which weakens the rule of
  one audience per workload in invariant I3.
- User identity as an unverified claim in the SOAP or JMS
  message — rejected, because that would be an implicit
  internal trust context, which the concept excludes by
  requiring every component to authenticate.
- Token exchange at every hop — rejected in this form: the
  exchange takes place once, at the frontend. An exchange at
  every hop would be additional effort without a proven
  benefit.

## References

- [concept-authentication.md](../concept-authentication.md) —
  scope in section 2; invariants I1, I2, I3, I5 and I7 in
  section 8
- [PDR-001](../pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — cleanup job without a user context; token propagation
  design assigned to story 34.5
- [ADR-003](ADR-003-async-soap-with-jms-request-reply.md) —
  one-way SOAP plus JMS request-reply path
- [ADR-014](ADR-014-authenticated-otlp-endpoint.md) —
  separate OTLP token with its own audience and scope
- TASK-34.1.1.3 — spike evidence on token format, `roles`
  claim, `client_credentials` and offline JWKS verification
- TASK-34.1.1.4 — spike evidence on PKCE login, role mapping,
  offline validation and the service-to-service path
- TASK-34.4.1 — IdP decision
- TASK-34.4.6 — spike evidence on token verification: RS256
  per client, explicit `iss`, `exp`, `aud` and `typ` checks,
  `id_token` rejected as bearer token
- TASK-34.4.8 — spike evidence on token exchange: RFC 8693
  exchange at `/oidc/token` preserves `sub`, carries
  `typ=at+jwt`, verifiable offline via JWKS; audience list
  and `allowed_resources` finding included
- Triggering task: TASK-34.4.3

## Nachtrag: Token carrier and workload audience/scope

- **Date:** 2026-12-14
- **Task:** `TASK-34.4.9`
- **Status:** remains `accepted`; this addendum records the
  prior fine-concept/design fixing and makes no new decision.
- **Sources:** `docs/fein-konzept-m4-anmeldung-und-token.md`,
  `docs/design-login-and-token-propagation.md` sections 5, 6
  and 8; TASK-59 option (c) for the collector audience.

### Decision recorded here

- **SOAP hop (frontend to backend):** the exchanged user
  token travels in the HTTP `Authorization: Bearer` header
  of the SOAP HTTP transport, set by the frontend SOAP
  client interceptor. It is not part of the SOAP body or a
  SOAP header element. The backend validates it before
  dispatch and requires audience `backend` and a present
  `sub`.
- **JMS reply hop (backend to frontend):** no bearer or user
  token is carried. The hop is authenticated by the
  per-workload broker credentials and by an HMAC-SHA256
  message MAC over correlation ID, error-flag property and
  XML payload, as already recorded as exception F7/H4 above.
- **OTLP hop:** the OTLP collector has its own audience
  `otlp-collector`. The frontend mints the browser telemetry
  token server-side with its own client (`frontend`, via
  token exchange with `allowed_resources` including
  `otlp-collector`) for that audience; the browser keeps it
  in memory only. The collector's `oidcauthextension`
  checks signature, issuer, audience and expiry — no scope
  and no `typ` check. An `id_token` is therefore dropped on
  audience grounds, per TASK-59 option (c). IdP client
  secrets are held separately per workload (B1).

| Workload | Client | Expected `aud` | Scope |
|----------|--------|----------------|-------|
| Frontend (BFF) | `frontend` | `frontend` | `openid profile` |
| Backend (SOAP) | `backend` | `backend` | none granted to callers |
| Operator services | `backend` (caller) | `operator-service` | `operator:invoke` |
| Cleanup job | `cleanup-job` | `cleanup-job` | none |
| OTLP collector | — (resource server) | `otlp-collector` | none, by decision |

The binding operator scope name is `operator:invoke`; the
IdP rejects dots in scope names, which supersedes the
design's earlier `operator.invoke` spelling.

### Begründung

A transport credential does not belong in the business
contract, must be evaluated before the endpoint runs, and
must not persist in the broker or dead-letter queue. The
collector extension cannot enforce `typ`, so separation
rests on the audience only the minted OTLP token carries.

### Konsequenzen

- Positive: each hop has a fixed carrier and each workload
  a fixed audience/scope; a wrong-audience token is rejected
  at its own endpoint (OTLP exports dropped, calculation
  continues).
- Negative: no Redis-like sharing is implied for tokens;
  per-workload client secrets must be provisioned, stored
  and rotated separately under invariant I7.
