---
id: TASK-34.4.6
title: Spike proves Java access token verification against the IdP
status: Done
assignee:
  - '@smith'
created_date: '2026-12-12 21:22'
updated_date: '2026-12-12 22:34'
labels: []
milestone: m-4
dependencies: []
parent_task_id: TASK-34.4
type: spike
ordinal: 71000
---

## Description

<!-- SECTION:DESCRIPTION:BEGIN -->
Spike per `docs/project-start.md` section 3: timeboxed; learning goal
instead of delivery goal. Spike code is NOT merged but discarded or
rewritten. Working area for throwaway artifacts is `.tmp/34.4.6/` in the
worktree; nothing there is committed. Evidence belongs as a comment on this
task and not as a file under `docs/`.

Scope: the spike answers how a Java service verifies the access token of the
IdP. The spike clarifies whether the IdP can be configured for RS256 as the
signature algorithm or whether a custom decoder for EdDSA and `typ: at+jwt`
is needed because Spring Security 7.2 cannot verify EdDSA and rejects
`at+jwt` by default. The spike delivers proof with commands and output and
no assumption. The spike also answers how `aud` and `typ` are checked and
that an `id_token` is never accepted as a bearer token. The result feeds
condition G2 and invariant I2 for TASK-34.4.1 and TASK-34.4.3.

Out of scope: merging spike code into the services is out of scope. Choosing
the IdP is out of scope and belongs to TASK-34.4.1. The real step-ca
integration is not part of this spike and belongs to story 34.7. A production
decoder implementation in the services is out of scope.
<!-- SECTION:DESCRIPTION:END -->

## Acceptance Criteria
<!-- AC:BEGIN -->
- [x] #1 The spike proves whether the IdP can issue RS256 access tokens that Spring Security 7.2 verifies without a custom decoder.
- [x] #2 The spike proves whether a custom decoder for EdDSA and typ at+jwt is required when RS256 is not configurable.
- [x] #3 The spike proves how aud and typ are checked on a resource server.
- [x] #4 The spike proves that an id_token is never accepted as a bearer token.
- [x] #5 The spike records its answer as a short report comment with command and output as evidence and without merged spike code.
<!-- AC:END -->

## Comments

<!-- COMMENTS:BEGIN -->
author: smith
created: 2026-12-12 21:39
---
Spike TASK-34.4.6 - Java access-token verification against Rauthy

Question: how does a Java (Spring Security 7.2) resource server verify the IdP access token - can Rauthy issue RS256 tokens that Spring verifies without a custom decoder, or is a custom decoder for EdDSA and typ=at+jwt required? How are iss/exp/aud/typ checked, can an id_token be used as bearer, and does JWKS verification work offline?

Setup: Rauthy 0.38.3 in a throwaway podman container (m4s346-rauthy) under .tmp/34.4/, Spring Boot 4.2.0 / Spring Security 7.2.0 / Nimbus JOSE JWT 10.9.1 / Java 25.0.5.1. Two clients: rs256-app (access_token_alg=RS256, id_token_alg=RS256) and eddsa-app (EdDSA). Tokens from password and client_credentials grants. No repository file changed; the container was removed afterwards.

Observed token shapes (header / selected claims):
- RS256 access: {"alg":"RS256","typ":"at+jwt"} iss=http://localhost:19443/auth/v1/ aud=rs256-app sub=<user> exp-iat=3600 roles=["user"]
- RS256 id_token: {"alg":"RS256","typ":"JWT"} aud=rs256-app typ(claim)=Id
- EdDSA access: {"alg":"EdDSA","typ":"at+jwt"}
- client_credentials access: same header, sub=null, azp=rs256-app

Q1 - Can the IdP issue RS256 access tokens that Spring Security 7.2 verifies without a custom decoder?
YES. Rauthy allows access_token_alg and id_token_alg per client; with RS256 the token is RS256/at+jwt. Spring's NimbusJwtDecoder verifies the RS256 signature against JWKS without custom code: GET /api/user with the RS256 access token -> 200. Only the validators must be configured explicitly (Q3).
Spring's default decoder rejects the token: "JOSE header typ (type) at+jwt not allowed" because the default validators expect typ=JWT.

Q2 - Is a custom decoder for EdDSA and typ=at+jwt required?
YES. SignatureAlgorithm.values() = [RS256, RS384, RS512, ES256, ES384, ES512, PS256, PS384, PS512] - no EdDSA. Nimbus's Ed25519Verifier additionally fails with NoClassDefFoundError: com/google/crypto/tink/subtle/Ed25519Verify (tink is not part of the Spring Boot 4.2 dependency set). A custom decoder that verifies EdDSA with JDK Signature.getInstance("Ed25519") over the JWKS OKP key works: EdDSA access token -> OK sub=<user> aud=[eddsa-app]; EdDSA id_token -> REJECTED "typ must be at+jwt but was JWT". EdDSA is feasible with custom code and without an extra dependency.

Q3 - How are iss, exp, aud and typ checked?
Validator chain on NimbusJwtDecoder: JwtTimestampValidator (exp/nbf), JwtIssuerValidator(issuer), audience validator, custom header-typ validator requiring at+jwt.
Measured:
- aud mismatch: "aud [rs256-app] does not contain eddsa-app"
- clock +2h: "Jwt expired at 2026-12-12T22:31:10Z"
- id_token: "typ must be at+jwt but was JWT"
- issuer wrong: "[invalid_token] The iss claim is not valid"; correct issuer -> errors=false
Pitfall: validateType(false) alone is NOT sufficient - the default validator list still rejects at+jwt ("the given typ value needs to be one of [JWT]"). The validator list must be replaced, not only the type check disabled.

Q4 - Is an id_token ever accepted as bearer?
NO with explicit typ=at+jwt and aud validators: GET /api/user with the RS256 id_token -> 401; with the EdDSA id_token -> 401. Without the typ validator the id_token verifies (validateType(false)(id_token) -> OK), so typ checking is mandatory.

Q5 - Does JWKS verification work offline (IdP unreachable)?
YES. With Rauthy stopped (podman stop m4s346-rauthy), GET /api/user with the RS256 access token -> 200 three times in 3.3-4.3 ms. The JWKS is cached; only an unknown kid triggers a refresh.

Additional path test: client_credentials token (sub=null) -> GET /api/user 401 ("missing sub"), GET /api/service 200. A user read path must reject a missing sub explicitly; the decoder alone accepts the token.

Recommendation for the ADR (IdP choice and token propagation):
- Prefer RS256 per client for Spring resource servers: no custom crypto code, standard NimbusJwtDecoder, EdDSA remains possible at the IdP.
- Always configure iss, exp, own aud and typ=at+jwt explicitly; never rely on Spring's default typ=JWT validator. Reject id_token as bearer. Require sub on user paths (service tokens have none) and authorize service-to-service by azp/aud, not sub.
- Keep JWKS offline verification; no per-request introspection.
---
<!-- COMMENTS:END -->
