# Design — Login, session, token propagation, role checks

[README](../README.md) → [docs/index.md](index.md) →
**design-login-and-token-propagation.md**

**Task:** TASK-34.5.1 (story 34.5, design lane)
**Status:** design fixing for stories 34.6 and 34.7. It does not
implement anything and changes no ADR, no specification text,
and no backlog file.
**Scope:** login flow, session handling, token propagation over
SOAP and JMS, role checks per component, and the OTLP token
path for M4. Schema, the read rule in detail, retention, and
the test design belong to TASK-34.5.2; they are touched here
only where token values feed them.

Every fixing cites its source with file and line. A behaviour
that is intended but not proven is written as a verification
condition with the owning story, never as a fact.

## 1. Decisions at a glance

1. The frontend is the confidential OAuth2 client and the
   browser-facing session holder (a backend-for-frontend role
   for the browser hop). The static WebUI holds no OAuth client
   secret and no refresh token.
2. The browser session anchor is a server-side session in the
   frontend process, referenced by an opaque HttpOnly, Secure,
   SameSite=Lax cookie. Tokens live only in that server-side
   session, never in the cookie value and never in browser
   storage.
3. CSRF protection for cookie-authenticated requests is the
   Spring Security synchronizer-token mechanism, checked on
   every state-changing request. SameSite=Lax is an additional
   layer, not the CSRF control itself.
4. The user context reaches the backend only through the token
   exchange at the frontend (FR-50). On the SOAP hop the
   exchanged token is carried in the HTTP `Authorization`
   header of the SOAP transport. It is not a SOAP body element
   and not a SOAP header element.
5. On the JMS reply hop no bearer token and no user token is
   carried. The hop stays message-authenticated: broker
   credentials authenticate the transport, and backend and
   frontend share a symmetric bootstrap secret (at least
   256 bit). The backend signs every field the frontend
   evaluates — correlation ID, error flag, and XML payload —
   with HMAC-SHA256 over a canonical UTF-8 encoding with a
   length prefix per field; the frontend verifies in
   constant time before accepting a reply. Rotation uses a
   transition window tied to the 4 s reply TTL (section
   6.4). No user token is stored in the broker. The
   correlation ID selects the reply and is not a credential.
   The user's `sub` does not cross from the backend to the
   operator services (section 6.4; decided 2026-12-13, H4).
6. The backend calls an operator service with its own service
   token (`client_credentials`, audience `operator-service`,
   scope `operator.invoke`). Operator services authorize by
   audience, scope, and assigned `azp`, never by `sub`.
7. The admin flag is the value `admin` inside the validated
   `roles` claim, mapped to the authority `ROLE_ADMIN`. No
   component derives a role from `sub`, from a username, or
   from request input.
8. Every user read and write path rejects a token without
   `sub`. The owner value always comes from the validated
   token `sub`, never from request input (N1, N2).
9. The browser obtains its OTLP token from the frontend over
   an authenticated, CSRF-protected request. The token is
   short-lived, carries audience `otlp-collector`, is kept in
   browser memory only, and is renewed through the same
   request. No scope is assigned or enforced for it. The
   frontend bearer path demands exactly audience `frontend`
   and rejects any token carrying `otlp-collector`
   (sections 4 and 8.2).
10. `allowed_resources` is set by an idempotent admin-API
    bootstrap step in story 34.7.3, under invariant I7. The
    declarative bootstrap cannot set this field.
11. The actuator endpoints are treated as an internal
    management surface: only `health` stays exposed, without
    details, on a separate management port that nginx does not
    route and compose does not publish. `info` is not exposed
    over the web. Decided by the human on 2026-12-13
    (section 10).

## 2. Login flow end to end (acceptance criterion 1)

The IdP login page is the login; the WebUI has no login form
of its own (docs/SPECS.md:122, FR-46; docs/concept-authentication.md:29-30).

Note on the static shell: the WebUI shell itself is served
unauthenticated and contains no data; every `/api/` path is
protected. This is an interpretation of FR-40 that the
documentation lane of story 34.7 records in the
specification, analogously to the actuator exception in
section 10.

1. An unauthenticated browser loads the static WebUI shell
   from nginx. The shell shows a sign-in entry point and no
   credential form. All `/api/` calls without a session are
   rejected by the frontend with HTTP 401.
2. The sign-in entry point starts the Authorization Code flow
   at the frontend OAuth2 client
   (`/oauth2/authorization/rauthy` naming is fixed in story
   34.6). The frontend builds the authorize request with
   `response_type=code`, the fixed registered `redirect_uri`
   of its callback endpoint, `state`, `nonce`, and a PKCE
   S256 challenge. PKCE is forced with `withPkce()` because
   Rauthy does not require it for confidential clients and
   Spring Security 7.2 adds it automatically only for public
   clients (task TASK-34.1.1.4, comment of 2026-12-12 16:56,
   PKCE paragraph; docs/uebergabe-m4.md:530-531).
3. The browser follows the redirect through nginx to the IdP.
   Only the required OIDC paths are exposed, admin paths stay
   blocked, and the upstream is verified against the step-ca
   trust anchor (docs/SPECS.md:291, NFR-28;
   docs/concept-authentication.md:200-202, invariant I6).
   PKCE with S256 from a Spring Boot client and the login at
   the IdP page are spike-proven
   (docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:59-62).
4. After sign-in the IdP redirects to the frontend callback
   with `code`, `state`, and `iss`. The frontend validates
   `state`, then exchanges code and verifier server-side at
   the IdP token endpoint using its confidential client
   credential. The client secret comes from the environment
   or an unversioned read-only mount, never from the
   repository or the image (docs/concept-authentication.md:203-206,
   invariant I7; docs/SPECS.md:292, NFR-29).
5. The frontend validates the `id_token` returned to it for
   this login (signature via JWKS, `iss`, `aud`, `exp`,
   `nonce`). The `id_token` proves the sign-in to the client
   only; it is never forwarded and never accepted as a bearer
   token anywhere (docs/concept-authentication.md:183-185,
   invariant I2;
   docs/adr/ADR-012-token-propagation-service-to-service.md:26-32).
6. The frontend creates the server-side session (section 3),
   stores the access token and the refresh token only in
   that session, and maps the `roles` claim of the access
   token to Spring authorities: `ROLE_ADMIN` for `admin`,
   `ROLE_USER` for `user`. This mapping is spike-proven for
   login and for the resource-server converter
   (TASK-34.1.1.4, comment of 2026-12-12 16:56, Q2 paragraph,
   lines 80-83 of that file).
7. The browser receives only the opaque session cookie
   (section 3). From then on, JavaScript calls `/api/` on the
   same origin; the frontend reads the tokens from the
   session server-side. A page reload re-establishes the
   usable state through the session cookie alone; the
   in-memory OTLP token is fetched again (section 8).
8. Non-browser API clients (automated tests) may instead call
   the frontend REST API directly with a user access token
   as bearer token. That token must pass the common
   validation of section 4, must carry exactly audience
   `frontend`, and must carry a present `sub`
   (docs/concept-authentication.md:34, E2E covers browser
   login and API tests with a token). A token carrying
   audience `otlp-collector` is rejected on this bearer
   path even if it also carries `frontend` (section 4,
   negative test FE-OTLP-NEG).

### RP-initiated logout

Logout follows PDR-001 Q4 option A: RP-initiated logout ends
the IdP session and the application session; afterwards a
new sign-in is required and polling stops
(docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:234-257;
docs/SPECS.md:123, FR-47).

1. The user triggers logout in the WebUI. The frontend
   accepts the logout request only as a CSRF-protected POST
   on the authenticated session.
2. The frontend invalidates the server-side session, which
   destroys the stored access and refresh tokens with it,
   and clears the session cookie.
3. The frontend redirects the browser to the IdP
   end-session endpoint with `id_token_hint` set to the
   `id_token` of the ended login and `post_logout_redirect_uri`
   set to the one fixed, registered value
   (docs/concept-authentication.md:190-193, invariant I4;
   docs/adr/ADR-013-session-storage.md:47-50). The round trip
   back to the application is spike-proven
   (TASK-34.1.1.4, additional-notes comment, logout paragraph).
4. The WebUI stops polling when the session ends: in-flight
   and later `/api/` calls return 401, the script clears its
   in-memory tokens, and protected views lead back to the
   sign-in entry point. Browsers can therefore not keep
   calculating on a dead session (docs/SPECS.md:123, FR-47).

## 3. Session handling (acceptance criterion 2, part)

Invariant I4 fixes the browser-side constraints: no refresh
tokens in browser storage, HttpOnly, Secure and SameSite
cookies or a BFF, access token in memory, logout with
`id_token_hint` and a fixed `post_logout_redirect_uri`
(docs/concept-authentication.md:190-193). ADR-013 fixes the
same browser anchor and leaves the concrete store open
(docs/adr/ADR-013-session-storage.md:43-69). This design
fixes that store:

- **Store:** server-side sessions held by the frontend
  process (Spring Session in-memory store). The cookie
  carries only an opaque session reference; it carries no
  token, no `sub`, and no role. A frontend restart ends all
  sessions; users sign in again. No distributed cache is
  introduced, because no source document names one
  (docs/adr/ADR-013-session-storage.md:110-113), and no
  tokens are stored in the database
  (docs/adr/ADR-013-session-storage.md:118-121).
- **Single-instance boundary:** M4 operates exactly one
  frontend instance. This is a boundary of the store
  decision, not an open question: a second instance or a
  rolling restart would require sticky sessions or a
  shared store and is not part of M4. Story 34.6 records
  this operating assumption in its task list.
- **Cookie attributes:** `HttpOnly`, `Secure`, `SameSite=Lax`,
  `Path=/`. Lax is chosen over Strict because the IdP
  redirect back to the frontend callback is a cross-site
  top-level GET navigation that must carry the flow state;
  Lax admits exactly that safe navigation class. `SameSite=None`
  is rejected: it would needlessly allow cross-site POST
  carriage. This fixes the SameSite value routed by finding
  34.4-R5 (docs/adr/ADR-013-session-storage.md:43-45).
- **CSRF:** the session-authenticated frontend endpoints run
  with Spring Security CSRF protection (synchronizer token
  bound to the session). The WebUI sends the token in a
  header on every state-changing request (calculate submit,
  logout POST, OTLP-token request). Safe methods stay
  CSRF-exempt under the framework default. Bearer-authenticated
  service endpoints (backend SOAP validation, operator calls)
  do not use ambient cookie credentials and stay outside the
  CSRF mechanism. The exact token delivery shape (endpoint
  or response header) is fixed in story 34.6.
- **Tokens in the session:** the session record holds the
  current access token, the refresh token, the `id_token`
  needed as logout hint, the mapped authorities, and the
  `sub`. None of this leaves the frontend except the
  exchanged backend token on the SOAP hop (section 6) and
  the short-lived OTLP token to the browser (section 8).
- **Access-token lifetime:** the design value is 3600 s for
  the frontend client, matching the lifetime the spikes
  observed for issued access tokens
  (TASK-34.4.6, comment of 2026-12-12 21:39, token-shape
  lines 62-66; TASK-34.1.1.4, service-path comment, line 117).
  The value is configured on the IdP client in story 34.7.3;
  it is a design fixing, not a spike guarantee for the
  exchange grant (see verification condition VC-2).
- **Refresh and session lifetime:** the refresh token is
  used only server-side, proactively before access-token
  expiry and on demand before an exchange. The session
  continues until the refresh fails, the IdP session ends,
  or logout occurs; no local lifetime extends past the IdP
  decision (docs/adr/ADR-013-session-storage.md:67-69). No
  numeric session lifetime is fixed beyond that rule; the
  IdP-side values are part of the client bootstrap in story
  34.7.3.

### Silent refresh: intent, verification condition

The product intent is decided: an expiring token is
refreshed silently until the IdP session ends, and only then
is a new sign-in required
(docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:252-257).
ADR-013 states plainly that this is an intent with a
verification condition, not proven behaviour
(docs/adr/ADR-013-session-storage.md:52-59), and FR-47 carries
the same qualification (docs/SPECS.md:123). This design
therefore does not claim the mechanism works. It fixes the
mechanism to be built — server-side refresh-token use inside
the BFF session, never a browser-held refresh token — and
binds the intent to verification condition VC-1 in
section 12, owned by story 34.7.6. If VC-1 fails, the
product intent is unmet and the failure is reported; storing
a refresh token in the browser is not an accepted fallback
(docs/adr/ADR-013-session-storage.md:105-109).

## 4. Common token validation

Every receiving component validates a presented bearer token
the same way (invariant I2, docs/concept-authentication.md:183-185;
docs/SPECS.md:124, FR-48):

1. Signature verifies against the IdP JWKS. RS256 per client
   is the chosen algorithm for the Java services because
   Spring Security 7.2 verifies RS256 without a custom
   decoder, while EdDSA needs one
   (docs/adr/ADR-010-rauthy-as-identity-provider.md:69-75;
   TASK-34.4.6, comment lines 68-73 and 92-95). The IdP
   client configuration in story 34.7.3 must therefore set
   RS256 for access tokens of the Java workloads.
2. `iss` equals the single global issuer of the IdP. The
   issuer is global while audience is per client
   (docs/concept-authentication.md:75-77).
3. `exp` (and `nbf`) is valid at receipt time.
4. The token `aud` contains the receiving workload's own
   audience from the table in section 5. Presence of the own
   audience is required; other audiences may co-exist,
   because the exchanged token carries
   `aud=[frontend,backend]`
   (TASK-34.4.8, comment of 2026-12-12 21:58, lines 47-51).
   One exception is fixed: the frontend bearer path demands
   exactly audience `frontend` and rejects any token that
   also carries `otlp-collector`, so an OTLP token can
   never double as an API token (negative test FE-OTLP-NEG,
   sections 8.2 and 12, VC-16).
5. The JOSE header `typ` is exactly `at+jwt`. An `id_token`
   (header `typ` `JWT`) is thereby rejected as a bearer
   token (docs/adr/ADR-010-rauthy-as-identity-provider.md:71-73).
   This `typ` rule applies to the Java resource servers. The
   OTLP collector is the exception: its extension performs no
   `typ` check, and the `id_token` separation there rests on
   the endpoint's own audience instead (section 8.2, VC-7,
   TASK-59 option (c)).

Implementation fixing from the spike: the Spring Security
default validator list rejects `at+jwt`, and disabling the
type check alone is not sufficient. The validator list on
the decoder must be replaced with explicit validators for
timestamp, issuer, audience, and header type
(TASK-34.4.6, comment lines 75-85, in particular line 82).
Offline verification via cached JWKS is proven and required:
services keep accepting correctly signed tokens while the
IdP is briefly unreachable, refreshing the key set on an
unknown `kid` (TASK-34.4.6, comment lines 87-88).

Validation and authorisation stay separate steps. The
decoder alone accepts a service token on a user path; the
`sub` requirement of section 7 is an authorisation rule on
top of validation (TASK-34.4.6, comment line 90).

## 5. Clients, audiences, and scopes per workload

One OIDC client per workload, each with its own audience
and the smallest scope (docs/concept-authentication.md:186-189,
invariant I3; docs/SPECS.md:125, FR-49). ADR-012 fixes the
mechanism and leaves names and values to this design
(docs/adr/ADR-012-token-propagation-service-to-service.md:39-56).
This design fixes them:

| Workload | Client | Expected `aud` | Scope |
|----------|--------|---------------|-------|
| Frontend (BFF, REST) | `frontend` | `frontend` | `openid profile` |
| Backend (SOAP) | `backend` | `backend` | none granted to callers |
| Operator | `operator-service` | `operator-service` | `operator.invoke` |
| Cleanup job | `cleanup-job` | `cleanup-job` | none |
| OTLP collector | — (resource server) | `otlp-collector` | none, by decision |

Reading of the table:

- `frontend` is the confidential client of the login flow
  (section 2). User access tokens issued to it carry
  audience `frontend` (TASK-34.4.8, comment line 47). The
  `groups` scope is not requested: the `roles` claim is
  present in the access token without it, while `groups`
  appeared only when that scope was requested in the
  authorization-code flow (TASK-34.1.1.3, comments of
  2026-12-12 18:19, lines 74-80 of that file).
- For the backend, the exchanged token must contain
  audience `backend` (docs/SPECS.md:126, FR-50). The
  receiving service must require its own audience and must
  not accept a token without it
  (docs/adr/ADR-012-token-propagation-service-to-service.md:58-71).
  The original token presented directly at the SOAP endpoint
  (audience `frontend` only) is therefore rejected; the
  exchange is mandatory, with no fallback to a service
  token (docs/SPECS.md:126, FR-50).
- The four operator instances (add, sub, mul, div) are one
  workload definition behind one client and one audience.
  They are stateless, accept the same request shape, and are
  reached through the allow-listed routing of the backend
  (docs/architecture.md:69-78). A backend token for
  `operator-service` proves the calling workload at every
  operator instance and proves nothing at the frontend or
  the backend. One shared client with identical audience
  and scope for all four operator kinds was decided by the
  human on 2026-12-13 (section 13, item H3).
- The cleanup job receives a token under its own client; no
  component accepts that token as a user context, and it is
  presented to no resource server in M4 (docs/SPECS.md:127,
  FR-51). Its database access uses its own H2 credentials,
  not a bearer token.
- The collector is not an OIDC client; it is the resource
  server for audience `otlp-collector` (section 8).

Service identity never rests on `azp` alone. The spike showed
the same `azp` on user and service tokens, so identity
follows from the workload's own client, its audience, and
its scope; `azp` is assigned to a role explicitly per client
(docs/adr/ADR-012-token-propagation-service-to-service.md:47-56;
docs/concept-authentication.md:186-189).

### Negative tests for a missing audience (D4)

Each receiving workload gets a named negative test in story
34.7.5 (operator and collector cases also in 34.7.8):

- `FE-AUD-NEG`: a valid token whose `aud` does not contain
  `frontend` is rejected at the frontend REST API.
- `BE-AUD-NEG`: the unexchanged user token (`aud` without
  `backend`) and an exchanged token without `backend` are
  rejected at the SOAP endpoint before any calculation,
  database write, or queue publish.
- `OP-AUD-NEG`: a token without `operator-service` in `aud`
  (for example the backend-audience token) is rejected at
  every operator service.
- `OTLP-AUD-NEG`: a token without `otlp-collector` in `aud`
  (for example the API access token) is dropped at the OTLP
  endpoint with HTTP 401 while calculation continues.
  The audience rejection at the collector extension is
  spike-proven (TASK-34.4.7, facts lines 73-78).

## 6. Token propagation per hop (acceptance criterion 2)

### 6.1 Browser to frontend

The browser authenticates with the session cookie (section
3) or, for non-browser clients, with a bearer user token of
audience `frontend` (section 2, step 8). The frontend
derives the acting user from the validated principal: `sub`
for ownership, the `roles` claim for the admin flag
(section 7). No owner or role value is read from request
bodies, query parameters, or custom headers.

### 6.2 Frontend to backend (SOAP)

The token carrier on this hop — open in ADR-012
(docs/adr/ADR-012-token-propagation-service-to-service.md:106-112)
and in section 4 of the specification (docs/SPECS.md:195-200)
— is fixed as follows:

- **Exchange:** for each calculate submit, the frontend
  exchanges the signed-in user's current access token at the
  IdP token endpoint (RFC 8693) for a token carrying
  audience `backend` and the user's `sub` unchanged. The
  exchange preserves `sub`, carries `typ: at+jwt`, and
  verifies offline via JWKS; all three are spike-proven
  (docs/adr/ADR-010-rauthy-as-identity-provider.md:60-67;
  TASK-34.4.8, comment lines 41-51). If the exchange fails,
  the request is rejected with a generic error; falling
  back to a service token without user context is forbidden
  (docs/SPECS.md:126, FR-50;
  docs/adr/ADR-012-token-propagation-service-to-service.md:138-142).
- **Carrier:** the exchanged token travels in the HTTP
  `Authorization: Bearer` header of the SOAP HTTP transport,
  set by a client interceptor on the frontend SOAP client.
  It is not added to the SOAP body (operands and operator
  only, docs/SPECS.md:172-174) and not added as a SOAP header
  element next to the correlation ID element that the WSDL
  already defines (backend/src/main/resources/ws/calculator.wsdl:24
  and :49). A transport credential does not belong into the
  business contract, must not be written into message logs
  or stored rows, and must be evaluated before the endpoint
  runs.
- **Validation point:** the backend validates the header
  token (section 4, own audience `backend`, present `sub`)
  in a filter or interceptor before the SOAP endpoint is
  dispatched. An invalid or missing token is rejected at the
  transport layer; the endpoint is not invoked, nothing is
  written to H2, and nothing is published to JMS. Business
  errors keep their existing channel; no SOAP fault is used
  for authentication failure, consistent with the rule that
  SOAP faults occur only for protocol-level errors before
  acceptance (docs/SPECS.md:115, FR-39).
- **Owner:** the endpoint takes the owner from the validated
  token `sub` of this hop, never from the SOAP body, the
  correlation header, or any other input
  (docs/SPECS.md:119, FR-43). The write-path detail belongs
  to TASK-34.5.2; the token source is fixed here.
- **Lifetime of the exchanged token:** design value 300 s,
  minted per submit and used once. The IdP-side feasibility
  of issuing that short a lifetime for the exchange grant is
  not spike-proven; verification condition VC-2 binds it.

### 6.3 Backend to operator services

Whether `sub` crosses this hop was left open by condition D3
(docs/adr/ADR-012-token-propagation-service-to-service.md:73-83).
Decision: **it does not cross.** Hops without a user
reference carry the calling workload's service token
(docs/adr/ADR-012-token-propagation-service-to-service.md:41-42;
docs/SPECS.md:198-200).

- The backend obtains a `client_credentials` token under its
  own client `backend`, audience `operator-service`, scope
  `operator.invoke`, and keeps it in memory only until
  shortly before expiry. Design lifetime 300 s (VC-2).
- The token travels in the `Authorization` header of the
  existing internal `POST /calculate` JSON call
  (operator-java/OperatorController.java:21-24;
  docs/architecture.md:73-76). The JSON body stays
  `{a,b,operator}`; no user identity enters it.
- The operator service authorizes by validated audience
  `operator-service`, scope `operator.invoke`, and the
  explicitly assigned `azp` of the backend client. It does
  not evaluate `sub` and does not need the `roles` claim;
  service-to-service authorisation uses client, audience,
  and scope, not `sub` (docs/SPECS.md:125, FR-49).
- The operator hop stays inside the 1 s budget (spike
  measurement: median 4.1 ms, p95 6.6 ms,
  TASK-34.1.1.4, comment lines 85-90). Offline JWKS
  validation keeps the IdP off this hot path.

### 6.4 Backend to frontend (JMS reply)

The result returns over the shared reply queue
`calculator.results`, selected by correlation ID, with a 4 s
TTL (docs/SPECS.md:180-193). The carrier fixing for this hop:
decision H4 replaces the ADR-012 rule for this one hop —
ADR-012 states that hops without a user reference carry the
calling workload's service token
(docs/adr/ADR-012-token-propagation-service-to-service.md:41-42);
this reply hop instead carries broker credentials plus the
message MAC below. A supplement to ADR-012 recording this
exception is routed to the documentation lane of story 34.5
(section 12); ADR-012 itself is not changed here.

- **No bearer token is carried on the JMS hop.** The reply
  message keeps its current properties (correlation ID,
  error flag) and its XML payload, and gains only the MAC
  property of the message authentication below
  (backend-java/reply/ReplyPublisher.java:36-44).
  Putting the exchanged user token into a message property
  would persist a user credential in the broker and
  potentially in the dead-letter queue; nothing on this hop
  needs to re-prove the user, because the backend already
  authenticated the submitter on the SOAP hop and the
  frontend already authenticated the session that armed the
  reply consumer before sending
  (docs/SPECS.md:104, FR-28).
- **Transport authentication:** the producer and consumer
  authenticate to Artemis with their own workload broker
  credentials from environment configuration, never with
  shared default credentials (docs/SPECS.md:279, NFR-16;
  docs/SPECS.md:287, NFR-24). Broker credentials stay the
  transport authentication of this hop; they are not user
  tokens, and the design keeps them separate per workload
  in story 34.7.
- **Message authentication (decided 2026-12-13, H4):**
  backend and frontend share one symmetric bootstrap
  secret of at least 256 bit. The backend signs every
  reply with HMAC-SHA256 over all fields the frontend
  evaluates — the correlation ID, the error-flag property,
  and the XML payload — in this fixed field order, so the
  error flag cannot be flipped without breaking the MAC
  and a signature cannot be carried over to another
  message. The canonical input is UTF-8 with a length
  prefix per field. The frontend recomputes the MAC and
  compares it in constant time before it accepts a reply
  for delivery; there is no partial acceptance. Transport
  authentication does not replace this check, and this
  check does not replace the broker credentials. The
  shared secret is a bootstrap secret under invariant I7
  and NFR-29: from environment variables or an unversioned
  read-only mounted file, never in the repository, never
  in an image, and never in the message itself
  (docs/concept-authentication.md:203-206, I7;
  docs/SPECS.md:292, NFR-29). Provisioning belongs to
  story 34.7.3; the signing and verifying wiring belongs
  to story 34.7.5.
- **Secret rotation:** both keys are provisioned under I7
  and NFR-29 in separate slots. The backend signs with the
  new key from the start of the transition; the frontend
  accepts the old and the new key during the window. The
  window is tied to the reply lifetime: it stays open at
  least until every reply signed under the old key has
  expired by its 4 s TTL
  (docs/SPECS.md:105, FR-29), with a margin for the
  consumer window of FR-28
  (docs/SPECS.md:104). Once the window has elapsed, the
  frontend drops the old key; a late old-signed reply is
  then discarded into the timeout path below. Rotation
  without an outage window is verification condition VC-15,
  routed to stories 34.7.3 and 34.7.5.
- **Correlation ID is a selector, not a credential.** The
  frontend accepts a reply only for a correlation ID it
  generated for an armed consumer of the authenticated
  session (docs/SPECS.md:108, FR-32; docs/SPECS.md:104,
  FR-28). The correlation ID is no substitute for the
  signature. A reply that matches no armed consumer of
  that session is discarded. Session binding and signature
  verification are verification condition VC-5 and VC-14,
  because the current consumer is per-request and both
  rules are new in M4.
- **Invalid or missing signature:** the reply is discarded
  and no result is delivered from it. The waiting request
  then runs into the existing timeout path: the consumer
  expires after 4 s and the stored result takes status
  `timeout` (docs/SPECS.md:104, FR-28; docs/SPECS.md:107,
  FR-31). No error detail about the signature reaches the
  user or a stored row.
- **Replay bound:** the correlation ID is unique per
  request (docs/SPECS.md:108, FR-32), replies live only
  inside the 4 s consumer and TTL window
  (docs/SPECS.md:105, FR-29), and the MAC binds correlation
  ID, error flag, and payload together. Together these
  bound a replay to the armed consumer of that one
  request. The implementation must verify the signature
  before every delivery, accept at most one verified reply
  per armed consumer, and never reuse a correlation ID.
- **Signature handling:** the signature is a MAC value
  bound to the signed fields of one reply. It carries no
  user identity, is no substitute for a user token, and is
  never written to logs or stored rows. A copy that
  reaches the dead-letter queue holds only that bound MAC
  value — no secret and nothing reusable for another
  message.
- **Residual risk, narrowed:** broker credentials alone
  let a holder read a reply in transit, but without the
  shared secret they cannot inject a reply the frontend
  will accept. Correlation IDs remain UUIDs and the broker
  stays reachable only inside the compose network. This
  narrows the risk; it does not remove the need to protect
  both the broker credentials and the shared secret.

### 6.5 Cleanup job

The cleanup job acts under its own client `cleanup-job`
without a user context and never appears as an author in a
user's history (docs/SPECS.md:127, FR-51). It receives no
user token, presents its token to no resource server, and
has no write access to the user assignment (invariant I3,
docs/concept-authentication.md:186-189). How it enumerates
owners without a `sub` belongs to TASK-34.5.2.

## 7. Role checks per component (acceptance criterion 3)

### 7.1 The two values and where they come from

- **Owner:** the `sub` claim of the validated user token.
  On REST reads the frontend takes `sub` from the session
  principal or the validated bearer token; on the SOAP write
  path the backend takes `sub` from the exchanged token
  (section 6.2). The owner is never taken from request
  input, on any path (docs/SPECS.md:119, FR-43;
  docs/SPECS.md:231-232). This closes routed note N2.
- **Admin flag:** the value `admin` inside the validated
  `roles` claim, mapped to authority `ROLE_ADMIN`
  (section 2, step 6). The check is membership of the string
  `admin` in the `roles` claim of a token that passed
  section 4. It is not a comparison of `sub` or username
  against `admin` (the admin user's name merely matches the
  role, docs/concept-authentication.md:31-33), and never a
  request parameter, header, or body field. The read rule
  that consumes this flag (which entries `admin` may open)
  is fixed in PDR-001 C1/C2 as amended and in FR-41/FR-42
  and is designed in detail by TASK-34.5.2
  (docs/SPECS.md:117-118). This design fixes only the source
  and the claim path.

### 7.2 Rejection of service tokens on user paths (N1)

Service tokens have no `sub` claim (TASK-34.1.1.4, service
comment, line 117), and exchanging a service token keeps
`sub` absent, so the exchange guarantees no `sub`
(TASK-34.4.8, comment line 53;
docs/adr/ADR-010-rauthy-as-identity-provider.md:60-67).
Therefore:

- Every user read path (frontend history and result reads)
  and every user write path (backend SOAP calculate)
  rejects a validated token whose `sub` is missing or empty,
  after signature/audience/type validation. The rejection is
  an authorisation result (HTTP 401 at the transport layer),
  and no calculation, row, or reply is produced.
- The decoder accepting such a token is expected behaviour;
  the `sub` check is a separate, explicit authorisation step
  (section 4; TASK-34.4.6, comment line 90). Rejection of a
  token without `sub` on product user read paths is anchored
  in story 34.7 and is not claimed as spike-proven
  (docs/adr/ADR-012-token-propagation-service-to-service.md:99-104).
- The `NOT NULL` part of note N1 concerns the schema and is
  routed to TASK-34.5.2
  (docs/uebergabe-m4.md:381-383); the rejection rule is
  fixed here.

### 7.3 Per-component checks

- **nginx:** TLS termination, routing by path. No role
  check; admin IdP paths stay blocked (invariant I6).
- **WebUI (static):** no authentication in the page itself
  and no authorisation decisions; UI state is not security.
- **Frontend REST:** session cookie or bearer user token.
  `sub` is required; owner and admin flag come only from
  the token.
- **Frontend to backend:** exchanged token (section 6.2).
  Exchange failure rejects; no service-token fallback.
- **Backend SOAP:** bearer exchanged token, audience
  `backend`. `sub` is required and becomes the owner; no
  admin-only operation exists here.
- **Operator services:** bearer service token, audience
  `operator-service`. Scope `operator.invoke` and assigned
  `azp` authorise; `sub` is not evaluated.
- **Cleanup job:** own client token. No user context and
  no write access to the owner assignment.
- **OTLP collector:** bearer token, audience
  `otlp-collector`. Audience only; no scope, no `sub`, no
  role, and no `typ` check (section 8.2, VC-7).
- **IdP:** user credentials at its login page. It issues
  the `roles` claim and never accepts product input as a
  role.

The frontend is the only component that needs the admin
flag in M4, because it serves the history and result reads
where the admin rule applies (docs/SPECS.md:117-118). The
admin read rule is therefore enforced in the frontend, the
component with the read paths; the backend uses `sub`
exclusively for attribution, knows no admin operation, and
any authenticated user, admin or regular, may submit a
calculation there. ADR-012 states this more broadly for
the backend
(docs/adr/ADR-012-token-propagation-service-to-service.md:66-68);
the precision to the frontend is routed to the
documentation lane of story 34.5, and ADR-012 is not
changed here. Whether the `roles` claim survives the
exchange is therefore irrelevant to this design and is not
required; if a later need appears, story 34.7 must prove
it first (VC-2).

## 8. OTLP token path (acceptance criterion 4)

### 8.1 Deviation from the criterion wording

Acceptance criterion 4 of TASK-34.5.1 reads: "The OTLP token
path is fixed with its own audience and own scope."
(task-34.5.1, line 30 of that file in the main checkout).
The human decision of 2026-12-12 superseded the scope part:
the OTLP endpoint is machine-to-machine communication; a
valid token for the endpoint's own audience is required and
no scope is assigned or enforced
(docs/adr/ADR-014-authenticated-otlp-endpoint.md:41-47;
docs/concept-authentication.md:194-199, invariant I5 exception;
docs/SPECS.md:128, FR-52). This design follows that decision
and states the deviation explicitly for the judge gate: the
criterion is fulfilled for audience, and its scope wording is
overruled by the later human decision. The human confirmed
this deviation from the wording of acceptance criterion 4
on 2026-12-13; the backlog lane records that confirmation
as a comment in TASK-34.5.1. No backlog file is changed by
this design (section 13, item H2).

### 8.2 How the browser obtains and renews the token (G3)

The browser telemetry token was routed as a design problem
(docs/concept-authentication.md:167-169; TASK-34.5 comment of
2026-12-12 18:33). ADR-014 fixes the endpoint side; the
browser side is fixed here:

1. The WebUI requests an OTLP token from the frontend
   (`POST /api/otlp-token` shape fixed in story 34.6) over
   the authenticated session, CSRF-protected like every
   state-changing session request. Only an authenticated
   session can obtain a token; unauthenticated callers get
   401 and send no telemetry.
2. The frontend exchanges the session user's access token
   server-side for a token with audience `otlp-collector`
   (same RFC 8693 mechanism as section 6.2, with
   `allowed_resources` including `otlp-collector`, section
   9). The exchange keeps the mechanism uniform: the
   frontend never hands its own client credential or a
   long-lived token to the browser. Unverified assumption:
   the audience behaviour of the exchange for the OTLP
   audience is not spike-proven. The spike proved only the
   backend exchange with `aud=[frontend,backend]`
   (TASK-34.4.8, comment lines 47-51); whether the OTLP
   token likewise still carries `frontend` is open. The
   design does not depend on the outcome: the frontend
   bearer path demands exactly audience `frontend` and
   rejects any token carrying `otlp-collector` (section 4).
   Named negative test: FE-OTLP-NEG — an OTLP token
   presented at the frontend bearer path is rejected even
   if its audience list also contains `frontend`, so it
   cannot act as an API token or survive a logout as one.
   Both the assumption and the test are verification
   condition VC-16, routed to stories 34.7.5 and 34.7.9.
3. The response body carries the short-lived token once.
   The WebUI keeps it in a JavaScript variable in memory
   only — never in browser storage, never in a cookie the
   script can read — and sends it as the `Authorization`
   header of OTLP exports to `/otlp/` through nginx, which
   passes the header unchanged
   (docs/adr/ADR-014-authenticated-otlp-endpoint.md:52-54).
4. **Lifetime and issuer (D7):** the OTLP token lifetime is
   fixed at 300 s design value; the issuer is the same
   single global IdP issuer as for every other token
   (section 4). ADR-014 requires a short lifetime without a
   number (docs/adr/ADR-014-authenticated-otlp-endpoint.md:41-44);
   300 s is this design's fixing for the bootstrap in story
   34.7.3 and is bound to verification condition VC-2.
5. **Renewal:** the WebUI requests a fresh token before
   expiry (at half-life by default) through the same
   endpoint, and once more on an OTLP 401 response. Renewal
   uses the still-valid BFF session server-side; the browser
   never sees a refresh token. On a page reload the token is
   simply fetched again.
6. **Failure behaviour:** if no valid token can be obtained
   or an export is rejected, telemetry is silently dropped,
   calculation continues, and the user is not told
   (docs/SPECS.md:128, FR-52;
   docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md:220-223).
   Tests make the gap visible through the collector metric
   `otelcol_receiver_accepted_spans` (delta 0 after invalid
   export, plus 1 after valid export), not through any user
   signal (docs/adr/ADR-014-authenticated-otlp-endpoint.md:56-59;
   TASK-34.4.7, facts line 80).

The collector extension verifies signature, issuer,
audience, and expiry, and checks no scope — spike-proven and
matching this decision
(docs/adr/ADR-014-authenticated-otlp-endpoint.md:71-74;
TASK-34.4.7, facts lines 73-79). It checks no token type:
in version 0.167.0 the `oidcauthextension` (go-oidc) performs
no `typ` check, so rejecting an `id_token` at the collector
through `typ: at+jwt` enforcement is not reachable (finding
34.4-R3, as superseded below). The human decided option (c)
in TASK-59: the OTLP token is separated by its own claim
value instead of by token type. The frontend mints it with
its own audience `otlp-collector`, a claim an `id_token`
cannot carry, and the collector checks exactly that audience
(with signature, issuer, and expiry). An `id_token`
presented at `/otlp/` is therefore dropped on audience
grounds, not on type grounds. No scope is introduced by this
decision: the extension checks no scope, and section 8.1
stands. Proving this behaviour against the real IdP JWKS
and the pinned Contrib image is verification condition VC-7
for story 34.7.8.

## 9. Admin-API bootstrap for `allowed_resources` (D5)

The exchange works only when `allowed_resources` is set on
the client; the declarative bootstrap cannot set it, only
the admin API can, and without it the IdP answers the
exchange with HTTP 400 `invalid_target`
(docs/adr/ADR-012-token-propagation-service-to-service.md:143-151;
TASK-34.4.8, comment line 55). ADR-010 records the same
constraint under invariant I7
(docs/adr/ADR-010-rauthy-as-identity-provider.md:91-109).
Design fixing, implementation in story 34.7.3:

1. **Order:** the declarative bootstrap creates roles,
   users, and clients first (reconcile on every start is
   spike-proven to be idempotent for that part,
   TASK-34.1.1.3, comment line 56). The admin-API step runs
   after the IdP reports healthy and before any service
   depends on an exchange succeeding.
2. **Content:** the step sets, per client, exactly the
   resources the exchange may request: `frontend` →
   [`backend`, `otlp-collector`]. No other client performs
   an exchange in M4, so no other client receives entries.
3. **Idempotence:** the step reads the current client
   configuration, compares the `allowed_resources` set, and
   writes only on a difference. A second run changes
   nothing. Idempotence of the admin-API step itself is not
   yet proven for any part; story 34.7.3 must demonstrate
   two consecutive runs with the second showing no change,
   plus a successful exchange per requested audience and
   the `invalid_target` refusal for an unlisted audience
   (VC-8).
4. **Secrets (I7):** the admin-API credential comes from
   the environment or an unversioned read-only mounted
   file; it never lands in the repository or an image, and
   the step runs inside the compose network — the admin
   paths stay blocked behind nginx (invariant I6,
   docs/concept-authentication.md:200-202). The step is a
   one-shot bootstrap job, not a browser-reachable endpoint,
   and fails closed: if the field cannot be set, story
   34.7.3 reports failure instead of starting services with
   a silently broken exchange path.

## 10. Actuator endpoints: decision (confirmed 2026-12-13)

Routed condition: this story decides how
`/actuator/health` and `/actuator/info` are treated under
FR-40 and NFR-14; story 34.7 implements
(docs/SPECS.md:116, FR-40; docs/SPECS.md:422-427, section 10;
docs/uebergabe-m4.md:489-495). Current state, read from the
worktree: frontend, backend, and operator service expose
`health,info` on their main ports
(frontend/src/main/resources/application.yml:21-25;
backend/src/main/resources/application.yml:22-26;
backend/operator-service/src/main/resources/application.yml:12-16),
reachable unauthenticated inside the compose network, not
routed by nginx. No compose healthcheck and no collector
component consumes these endpoints today
(README.md:120-124).

**Decision (confirmed by the human on 2026-12-13, item H1):**

1. `health` stays exposed for liveness, unauthenticated,
   but only as an internal management surface: on a
   separate management port per service, not published to
   the host, not routed by nginx. The response carries the
   aggregate status only (`{"status":"UP"}`), no component
   details. This keeps NFR-14 intact (nginx remains the
   only entry point, docs/SPECS.md:277) and preserves the
   standard probe the current tests from `main` assert.
2. `info` is removed from web exposure on all three
   services. No consumer is named in any source document,
   and build or version detail has no liveness function.
3. The hand-written `/health` controllers that co-exist
   today (README.md:122-123) are aligned by story 34.7 to
   the same rule, so that no second unauthenticated status
   surface remains outside this decision.
4. This is an explicit, narrow exception to a literal
   reading of FR-40 ("every component authenticates",
   docs/SPECS.md:116) for the status-only health probe
   inside the compose network. The documentation lane of
   story 34.7 records this exception in the specification;
   the decision itself is settled and no longer open.

**Rejected alternatives:**

- *Leave both endpoints as they are on the main ports.*
  Rejected: `info` serves no named consumer, and a
  management surface sharing the application port is one
  future nginx route or port publication away from public
  reachability.
- *Require a workload token for actuator access.*
  Rejected for health: a liveness probe that first needs a
  token from the IdP couples startup supervision to IdP
  availability and creates a chicken-and-egg dependency,
  while the status value carries no user data under the
  status-only rule. (No source document requires
  authenticated health detail in M4.)
- *Disable the actuator web endpoints entirely.* Rejected:
  it removes the standard liveness probe and the tests
  merged from `main`, and by itself would not satisfy FR-40
  either, because the hand-written `/health` controllers
  would remain unauthenticated.
- *Expose health and info through nginx.* Rejected:
  contradicts NFR-14 and publishes an internal surface at
  the single entry point (docs/SPECS.md:277).

## 11. Reading of the spike-coverage claim (34.4-R2)

ADR-010 states that the hard conditions from ADR-013 and
ADR-014 are covered by spike evidence
(docs/adr/ADR-010-rauthy-as-identity-provider.md:79-84).
Finding 34.4-R2 requires this claim to be narrowed; ADR-010
is not changed by this design
(docs/uebergabe-m4.md:478-479). The claim is to be read as
follows, and this design relies only on the narrow reading:

**Proven by spikes:** Authorization Code with PKCE (S256)
from Spring Boot (TASK-34.1.1.4, Q1 comment); the `roles`
claim in the access token and its authority mapping
(TASK-34.1.1.4, Q2 comment); offline JWKS verification with
the IdP stopped (TASK-34.1.1.4, Q3 comment; TASK-34.4.6,
comment lines 87-88); RS256-per-client verification with
explicit `iss`, `exp`, `aud`, `typ` checks and `id_token`
rejection in a Java resource server (TASK-34.4.6);
`client_credentials` tokens without `sub`
(TASK-34.1.1.4, Q4 comment); RP-initiated logout round trip
(TASK-34.1.1.4, additional-notes comment); the RFC 8693
exchange preserving `sub` with backend audience
(TASK-34.4.8); collector audience check, silent drop, and
the accepted-spans proof quantity (TASK-34.4.7); declarative
bootstrap reconcile idempotence (TASK-34.1.1.3, line 56).

**Not proven by any spike:** the concrete session store,
SameSite value, and CSRF mechanism (fixed by design in
section 3 only; ADR-013 leaves them open,
docs/adr/ADR-013-session-storage.md:60-69); silent refresh
across access-token expiry (intent only,
docs/adr/ADR-013-session-storage.md:52-59); numeric lifetimes
beyond the 3600 s the spikes observed; the browser OTLP
token obtain-and-renew path (explicitly out of spike scope,
TASK-34.4.7, lines 35-36); rejection of a missing `sub` on
product user paths (TASK-34.4.8, acceptance line 29);
`typ` enforcement at the collector — unavailable in the
pinned extension; VC-7 rests on the audience separation of
section 8.2 instead (TASK-59, option (c)); the physical
token carriers fixed in section 6; and the step-ca path
behind nginx (throwaway certificates only,
docs/adr/ADR-011-step-ca-tls-termination.md:25-27).

## 12. Verification conditions

Each condition names the story that must discharge it. A
condition is discharged by demonstrated behaviour in story
34.7, with evidence in the task, not by this document.

- **VC-1 — Silent refresh (34.7.6, re-checked in 34.7.10).**
  With a deliberately short access-token lifetime, an
  active user keeps calculating and polling across at least
  two access-token expiries without entering credentials;
  after the IdP session ends or logout occurs, refresh
  fails and every protected view requires a new sign-in.
  The refresh token never appears in browser storage or in
  a script-readable cookie. Source of the intent:
  docs/adr/ADR-013-session-storage.md:52-59.
- **VC-2 — Exchange and service-token lifetimes (34.7.5,
  bootstrap values in 34.7.3).** The exchange issues tokens
  with the design lifetimes of sections 6.2, 6.3, and 8.2
  (300 s) — or, if the IdP cannot issue per-grant lifetimes,
  the deviation is measured and reported instead of silently
  keeping 3600 s. Exchanged tokens preserve `sub` and carry
  `typ: at+jwt`; exchange failure rejects the submit with no
  service-token fallback and no writes.
- **VC-3 — Audience negative tests (34.7.5; collector in
  34.7.8).** The four named tests of section 5 pass,
  including rejection before endpoint invocation on the
  SOAP hop and silent drop with continuing calculation at
  the OTLP endpoint; FE-OTLP-NEG is covered by VC-16.
- **VC-4 — SOAP carrier (34.7.5).** The exchanged token
  arrives only in the HTTP `Authorization` header, is
  validated before dispatch, and a missing or invalid token
  produces no H2 row and no JMS message. The token is absent
  from SOAP bodies, stored rows, and logs.
- **VC-5 — JMS hop (34.7.5, behaviour re-checked in
  34.7.10).** Reply messages carry no bearer token; broker
  authentication uses per-workload credentials; a reply is
  accepted only by the armed consumer of the session whose
  submit generated its correlation ID, and only after the
  signature check of VC-14.
- **VC-6 — Operator authorisation (34.7.5).** An operator
  instance accepts only tokens with audience
  `operator-service`, scope `operator.invoke`, and the
  backend client's assigned `azp`; a user token and the
  backend-audience token are rejected, and no `sub` value
  is evaluated or required.
- **VC-7 — Collector `id_token` rejection via audience, not
  `typ` (34.7.8).** The pinned `oidcauthextension` 0.167.0
  (go-oidc) checks no token type, so the collector does not
  enforce `typ: at+jwt` (human decision TASK-59, option (c);
  section 8.2). Against the real IdP JWKS and the pinned
  Contrib image, the collector accepts the minted OTLP token
  carrying its own audience `otlp-collector` and drops an
  `id_token` presented as bearer token (HTTP 401,
  accepted-spans delta 0) because the `id_token` does not
  carry that audience. The collector checks signature,
  issuer, audience, and expiry — no scope and no `typ`.
- **VC-8 — `allowed_resources` bootstrap (34.7.3).** Two
  consecutive runs of the admin-API step leave the client
  configuration unchanged on the second run; exchanges for
  `backend` and `otlp-collector` succeed; an exchange for
  an unlisted audience is refused with `invalid_target`;
  no credential value is committed or baked into an image.
- **VC-9 — Browser OTLP token (34.7.9).** An authenticated
  browser session obtains, uses, and renews an
  `otlp-collector` token through the frontend endpoint of
  section 8.2 with no refresh token in the browser; an
  unauthenticated caller obtains none; failed telemetry
  leaves calculation unaffected and shows as a zero delta
  in `otelcol_receiver_accepted_spans`.
- **VC-10 — Logout (34.7.6, end-to-end in 34.7.10).**
  Logout invalidates the server session, ends the IdP
  session via RP-initiated logout with the fixed redirect,
  stops polling, and makes every protected view require a
  new sign-in.
- **VC-11 — Cookie and CSRF (34.7.6).** The session cookie
  carries HttpOnly, Secure, and SameSite=Lax; a
  state-changing session request without a valid CSRF token
  is rejected; a cross-site POST does not ride the session.
- **VC-12 — Actuator surface (34.7.5 with 34.7.4).** After
  implementation, `health` answers status-only on the
  management ports, `info` is not web-exposed, no actuator
  path is routed by nginx, and no management port is
  published to the host.
- **VC-13 — Validator replacement (34.7.5).** Product
  resource servers use the replaced validator list of
  section 4; a token with a wrong issuer, expired `exp`,
  missing own audience, or `typ` other than `at+jwt` is
  rejected, and an `id_token` is rejected as bearer token.
- **VC-14 — JMS reply signature (34.7.5; secret provisioning
  in 34.7.3 and wiring in 34.7.5).** Signing is HMAC-SHA256
  with a key of at least 256 bit over the canonical UTF-8
  encoding (length prefix per field) of correlation ID,
  error flag, and XML payload; verification compares in
  constant time with no partial acceptance. Cases: a reply
  with a valid MAC is accepted; a reply with a tampered
  payload is discarded; a reply with a flipped error flag
  is discarded (own negative case); a reply without a
  signature is discarded; a reply under a wrong correlation
  ID is discarded. Every discard delivers no result and
  leaves the waiting request in the timeout path of
  section 6.4. The shared secret is provisioned only under
  invariant I7 and NFR-29 (secret in environment or in an
  unversioned read-only mount; never in the repository, an
  image, the message, logs, or stored rows).
- **VC-15 — Secret rotation without an outage window
  (34.7.3 and 34.7.5).** During a rotation the backend
  signs with the new key while the frontend accepts old
  and new; replies signed under the old key remain
  acceptable until the window tied to the 4 s reply TTL
  has elapsed, and are discarded into the timeout path
  afterwards. No in-flight reply inside the window is lost
  to the rotation, and both keys are provisioned only
  under I7 and NFR-29.
- **VC-16 — OTLP exchange audience behaviour (34.7.5 and
  34.7.9).** The minted OTLP token's audience list is
  inspected against the unverified assumption of section
  8.2, step 2. Negative test FE-OTLP-NEG passes: an OTLP
  token presented at the frontend bearer path is rejected
  even when its audience list also contains `frontend`,
  regardless of what VC-16 finds about the exchange.

Story 34.6 turns these conditions into its task list and
fixes the remaining shapes named in sections 2, 3, and 8
(sign-in entry path, CSRF token delivery, OTLP-token
endpoint shape, session timeouts at the framework level).

## 13. Human decisions of 2026-12-13

The human decided all six points below on 2026-12-13. None of
them is open. What remains open is implementation and proof,
which lives in the verification conditions of section 12 and
in stories 34.6 and 34.7.

- **H1 — Actuator exception: decided 2026-12-13.**
  Status-only `health` on a separate internal management
  port, unauthenticated, not routed by nginx and not
  published on the host; `info` not exposed; the
  hand-written health controllers are aligned to the same
  rule in story 34.7; the documentation lane of story 34.7
  records the FR-40 exception in the specification
  (section 10).
- **H2 — Scope deviation in acceptance criterion 4: decided
  2026-12-13.** The decision of 2026-12-12 stands: the OTLP
  endpoint is machine-to-machine communication without a
  client scope; a valid token and the endpoint's own
  audience are required. The human confirmed the deviation
  from the criterion wording on 2026-12-13; the backlog lane
  records the confirmation as a comment in TASK-34.5.1. No
  criterion is changed by this design (section 8.1).
- **H3 — One operator client for all operator kinds: decided
  2026-12-13.** All four operator kinds share the client
  `operator-service` with identical audience and scope
  (section 5).
- **H4 — JMS reply hop without a user token: decided
  2026-12-13, with the message-authentication supplement.**
  No bearer token and no user token is carried or stored
  in the broker. Broker credentials authenticate the
  transport; backend and frontend additionally share a
  symmetric bootstrap secret, sign and verify each reply
  over all evaluated fields, discard replies with an
  invalid or missing signature into the existing timeout
  path, and keep the correlation ID a selector rather than
  a credential. The residual risk is narrowed, not removed:
  without the shared secret, broker credentials alone
  cannot inject an accepted reply (sections 6.4 and 12,
  VC-14).
- **H5 — Numeric lifetimes: decided 2026-12-13.** The 300 s
  values for exchanged, operator, and OTLP tokens and the
  3600 s user access token (sections 3, 6, and 8) stay
  design values, not measured facts, under VC-2.
- **H6 — Browser OTLP token path: decided 2026-12-13.** The
  browser obtains its OTLP token by exchanging the session
  user's token over an authenticated frontend endpoint
  (section 8.2).

**Collector token-type boundary (TASK-59, option (c)):**
decided by the human. The `oidcauthextension` 0.167.0
(go-oidc) performs no `typ` check, so VC-7 is not fulfilled
through `typ: at+jwt` enforcement at the collector. The
separation rests on the minted OTLP token's own audience
`otlp-collector` instead, which an `id_token` cannot carry
and which the collector checks (section 8.2, VC-7).

## 14. References

Path convention for Java source references in this document:
`backend-java/` stands for
`backend/src/main/java/io/github/mcchaos/distributedcalculator/backend/`,
`frontend-java/` stands for
`frontend/src/main/java/io/github/mcchaos/distributedcalculator/frontend/`,
and `operator-java/` stands for the concatenated prefix
`backend/operator-service/src/main/java/io/github/mcchaos/`
`distributedcalculator/operator/`.
The remainder after the prefix is the package path. Resource
references keep their literal `src/main/resources` path.

- [docs/SPECS.md](SPECS.md) — FR-40 to FR-52 (lines 116-128),
  section 4 (lines 130-209), section 5 (lines 210-246),
  NFR-14 (line 277), NFR-16 (line 279), NFR-24 (line 287),
  NFR-27 to NFR-29 (lines 290-292), section 10 (lines 394-427)
- [concept-authentication.md](concept-authentication.md) —
  scope (lines 23-34), IdP candidates and spike questions
  (lines 67-127), open questions (lines 155-169), invariants
  I1 to I8 (lines 171-208)
- [PDR-001](pdr/PDR-001-multi-user-roles-and-per-user-history.md)
  — spike facts relied on (lines 50-62), Q3 telemetry
  behaviour (lines 191-223), Q4 logout and silent refresh
  (lines 225-257), C1 to C4 and the amendment of 2026-12-13
  (lines 269-330)
- [ADR-010](adr/ADR-010-rauthy-as-identity-provider.md) —
  exchange evidence (lines 60-75), `allowed_resources`
  constraint (lines 91-109), spike-coverage claim narrowed
  in section 11 of this design (lines 79-84)
- [ADR-011](adr/ADR-011-step-ca-tls-termination.md) — TLS
  termination, port 8443, unspiked step-ca core
  (lines 25-49)
- [ADR-012](adr/ADR-012-token-propagation-service-to-service.md)
  — one client per workload (lines 39-56), exchange at the
  frontend (lines 58-71), hops without user reference
  (lines 73-83), open carrier point (lines 106-112),
  `allowed_resources` (lines 143-151)
- [ADR-013](adr/ADR-013-session-storage.md) — browser anchor
  (lines 43-50), silent-refresh intent (lines 52-59), open
  store and lifetimes (lines 60-69), rejected stores
  (lines 103-121)
- [ADR-014](adr/ADR-014-authenticated-otlp-endpoint.md) —
  extension and Contrib image (lines 32-39), own audience
  without scope (lines 41-47), silent drop (lines 49-50),
  proof metric (lines 56-59)
- [docs/uebergabe-m4.md](uebergabe-m4.md) — routed conditions
  D3 to D7 (lines 448-471), findings 34.4-R2 and 34.4-R5
  (lines 478-486), actuator condition (lines 487-503),
  known pitfalls (lines 524-543)
- [docs/architecture.md](architecture.md) — operator hop
  (lines 60-78)
- [docs/workflow.md](workflow.md) section 7 — write authority
  of the `governance` role for `docs/` (lines 236-249)
- TASK-34.5.1 — acceptance criteria 1 to 4 (lines 27-30 of
  that file) and routing comment (lines 36-40)
- TASK-34.5 — routed inputs G3, G4, F1 to F5, N1, N2
  (lines 50-65), spike carry-over and its correction
  (lines 98-107), D3 to D7 and 34.4-R2/R5 (lines 110-113)
- TASK-34.4.6 — RS256 verification, validator replacement,
  offline JWKS, missing-`sub` behaviour (comment lines 56-95)
- TASK-34.4.7 — collector extension, audience check without
  scope check, accepted-spans metric (comment lines 55-92)
- TASK-34.4.8 — exchange preserving `sub`, audience list,
  `allowed_resources` finding (comment lines 39-59)
- TASK-34.1.1.3 — token format, `roles` claim, bootstrap
  reconcile (comments lines 47-86)
- TASK-34.1.1.4 — PKCE login, authority mapping, operator
  budget, service path, logout (comments lines 52-147)
