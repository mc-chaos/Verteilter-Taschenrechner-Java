# ADR-013: Session storage for the authenticated WebUI

## Date and author

- **Date:** 2026-12-12
- **Author:** governance

## Task ID

`TASK-34.4.4`

## Status

`accepted`

## Context

M4 introduces authentication and authorization. The WebUI runs in
the browser, and the IdP login page is the login: the WebUI has no
login form of its own (concept-authentication.md, section 2;
PDR-001, decided item 4). The spike proved Authorization Code with
PKCE (S256) from a Spring Boot client and the RP-initiated logout
round trip back to the application (PDR-001, Context).

After sign-in the session carries tokens. The access token is a
signed JWT that carries a `roles` claim (PDR-001, Context); an
`id_token` must never be accepted as a bearer token (invariant
I2). Refresh tokens are part of the candidate IdP description
(concept-authentication.md, section 4). Secure cookies are
effective only over HTTPS; ADR-011 establishes step-ca TLS
termination by nginx on port 8443 for this context.

Where the session is stored is not yet decided by the concept:
section 7 lists "whether and where a session is stored" as an
open question owned by story 34.5, and PDR-001 (Q4) explicitly
leaves the storage location open. Invariant I4 binds the choice:
no refresh tokens in `localStorage`; HttpOnly, Secure and
SameSite cookies or a BFF; the access token in memory; logout
with `id_token_hint` and a fixed `post_logout_redirect_uri`.

## Decision

The browser-side anchor of the session is an HttpOnly, Secure
and SameSite cookie; no refresh token is stored in
`localStorage`, and the access token is kept in memory only.

Logout is RP-initiated, uses `id_token_hint` and a fixed
`post_logout_redirect_uri`, and ends the IdP session and the
application session (PDR-001, Q4). Afterwards every protected
view requires a new sign-in, and polling for results stops.

Silent refresh is intended: an expiring token is to be refreshed
silently until the IdP session ends; only then is a new sign-in
required. This is an intent with a verification condition, not
proven behaviour: it counts as proven only when the
implementation demonstrates silent refresh until the end of the
IdP session. That proof is part of the implementation, not of
this ADR.

Open in this ADR: whether the cookie itself carries tokens or
references a session held server-side by a BFF, which concrete
server-side store such a session uses, and any numeric lifetime.
Invariant I4 names "cookies or a BFF" without choosing between
them, and concept-authentication.md section 7 assigns the
whether-and-where question to story 34.5. This ADR therefore
fixes the browser-side constraints and the end of the session,
not that concrete store. No numeric session, access-token, or
refresh-token lifetime is fixed here; until the IdP session
ends or logout occurs, the session is intended to continue.

## Consequences

- Positive: a refresh token never lies in `localStorage`, and
  the access token stays in memory only (invariant I4).
- Positive: RP-initiated logout signs the user out at the IdP
  and in the application; "logged out" does not leave a usable
  IdP session behind on a shared machine (PDR-001, Q4).
- Positive: silent refresh, once proven in the implementation,
  keeps an active user working until the IdP session ends
  instead of interrupting them at access-token expiry.
- Negative: the price of the chosen storage is the TLS context
  it depends on: `Secure` cookies need the HTTPS entry point
  from ADR-011, and the session handling still has to be built
  and tested by the design and implementation stories.
- Negative: an access token kept in memory only does not by
  itself survive a page reload; re-establishing it depends on
  the session and refresh design of story 34.5.
- Negative: the concrete server-side holding and all numeric
  lifetimes remain open, so the implementation cannot be
  derived from this ADR alone.
- Risks: the session can outlive an individual access token by
  design, because silent refresh is intended until the IdP
  session ends. The exposure window is therefore the IdP
  session, not the expiry of a single access token.
- Risks: if silent refresh does not work as intended in the
  implementation, an active user is forced to sign in again.
  The intended behaviour stays unproven until the
  implementation demonstrates it.
- Risks: the cookie protections depend on TLS termination
  staying in place; without the HTTPS context of ADR-011, the
  `Secure` attribute loses its basis.

## Alternatives

- Session only in the browser, for example tokens in a cookie
  as the sole storage — rejected, because invariant I4 requires
  the access token in memory and forbids refresh tokens in
  `localStorage`; browser storage alone does not satisfy both
  rules for the two token types.
- Session in a distributed cache — rejected, because no cache
  component is named in the concept or the decided scope; it
  would add a runtime component that no source document
  requires for this session decision.
- No session of its own, with a new login at the IdP for every
  request — rejected, because PDR-001 Q4 intends silent refresh
  until the IdP session ends instead of repeated sign-ins for
  an active user.
- Tokens stored in the database — rejected, because invariant
  I4 names cookies or a BFF plus an in-memory access token, not
  a database, and the concept assigns the database schema
  change to per-user history attribution, not to token storage.

## References

- [concept-authentication.md](../concept-authentication.md) —
  decided scope in section 2, candidate token facts in
  section 4, the open whether-and-where question in section 7,
  and the session invariant I4 (with I2) in section 8
- [PDR-001](../pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — Q4 decision: RP-initiated logout ends the IdP and
  application sessions, and an expiring token is refreshed
  silently until the IdP session ends
- [ADR-011](ADR-011-step-ca-tls-termination.md) — step-ca TLS
  termination by nginx, the HTTPS context for `Secure` cookies
- TASK-34.4.4 — this triggering task

## Nachtrag: Concrete session store

- **Date:** 2026-12-14
- **Task:** `TASK-34.4.10`
- **Status:** remains `accepted`; this addendum records the
  prior design fixing and makes no new decision.
- **Sources:** `docs/design-login-and-token-propagation.md`
  section 3; `docs/fein-konzept-m4-anmeldung-und-token.md`
  sections 2 and 4 (S5).

### Decision recorded here

- The BFF holds the session server-side in the frontend
  process (servlet `HttpSession`, in-memory; no spring-session
  dependency); there is no Redis or other distributed cache.
  M4 operates exactly one frontend instance, so no shared store
  is needed.
- The browser carries only an opaque session reference in
  an `HttpOnly`, `Secure`, `SameSite=Lax` cookie (`Path=/`);
  it carries no token, no `sub` and no role. The access
  token is kept in memory only, server-side in the session.
- A frontend restart ends all sessions; users sign in again.
- Session expiry (or a refused refresh / ended IdP session)
  destroys the session; protected requests then answer
  `401` and a new sign-in is required.
- A role change detected on a refreshed access token
  discards the session instead of silently continuing with
  the old authorities.

### Begründung

Invariant I4 forbids browser-held refresh tokens and
requires the access token in memory. With a single
frontend instance, an in-memory store satisfies that
without introducing a cache component no source requires;
the cost — sessions end at a restart — is accepted.

### Konsequenzen

- Positive: no token material in browser storage; refresh
  and role checks stay server-side in the BFF.
- Negative: a second frontend instance or rolling restart
  would require sticky sessions or a shared store and a
  re-evaluation; that is not part of M4.
