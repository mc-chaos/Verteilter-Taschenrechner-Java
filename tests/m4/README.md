# M4 API, migration, read-rule and retention tests

Automated checks for TASK-34.7.10.1 and TASK-34.7.10.4: MIG, READ, HIST, RET,
the TASK-48 retention decision, API-4, API-5, VC-13 and a VC-1 counter-check,
plus PARALLEL-ISO-1, the both-order timeout proof (VC-H3), READ-TIMEOUT-GRACE,
VC-H4, SOAP-CARRIER-CC, JMS-MAC-CC and the SOAP-hop token exchange.

## Run

From the project root:

```bash
bash tests/m4/run.sh
```

The script builds the classpath with `./mvnw -o -pl frontend
dependency:build-classpath`, compiles the harness under `tests/m4/src` and runs
it. Generated files live under `tmp/m4/` (gitignored); the last run can be
saved with:

```bash
bash tests/m4/run.sh > tmp/m4/last-run.log 2>&1; echo $?
```

Exit code `0` means every check passed, `1` means at least one check failed
(the failing lines are printed as `FAIL` and repeated under `FAILED`).

## What it proves

- **API**: boots the frontend on a random port against in-memory H2, serves a
  local JWKS with a generated RSA key and drives the real HTTP API.
  Token negatives: missing token, `sub`-less token (API-4), `id_token` as
  bearer (API-5), wrong issuer (VC-13), expired token (VC-1 counter-check) and
  a foreign signature, each paired with a valid-token counter-check.
- **READ/HIST**: owner-only history, the admin union without an outer limit,
  the uniform 404, admin done/error reads, the timeout grace window, admin
  pending reads before and after resolution, and a regular user's foreign
  pending read.
- **MIG**: backfill of ownerless M1-M3 rows from the configured admin `sub`,
  done status, UUID correlation ids, no row loss, idempotence, `owner NOT
  NULL`, and the new done/error write path.
- **RET**: dry-run, apply, refusal without confirmation, the newest-10 cap,
  concurrent applies, deleted ids reading as 404, and the TASK-48 cases
  (marker required, generation mismatch aborts, only the configured admin
  `sub` is exempt, a second admin `sub` is not, former admin rows are capped
  after re-creation, the configured file is the sole exemption source).
- **PARALLEL-ISO-1** (TASK-34.7.10.4): three authenticated principals
  (`user1`, `user2`, `admin`) released together behind a barrier; each round
  proves owner-only delivery, the uniform 404 for every foreign read, and
  owner attribution of timeout entries. History listings are seeded
  concurrently and checked per owner and as the admin union.
- **VC-H3 both orders**: timeout insert first (the late backend row is
  discarded by the unique constraint) and backend done row first (the expiry
  transaction supersedes it to `timeout`); a foreign owner cannot supersede.
- **READ-TIMEOUT-GRACE / VC-H4**: the 60 s grace of a stored timeout row, the
  uniform 404 for foreign callers and admin, and concurrent repeated reads
  across the `pending` to `timeout` transition with no mixed snapshot.
- **SOAP-CARRIER-CC**: the exchanged token appears only in the HTTP
  `Authorization` header; the SOAP envelope carries the correlation ID and
  operands but no user or backend token.
- **JMS-MAC-CC**: a valid MAC resolves the request; a tampered payload, a
  missing signature and a wrong correlation ID are discarded and leave the
  request in the timeout path.
- **SOAP-hop exchange (VC-4)**: against a local token-endpoint double the
  user token is exchanged for a backend-audience token, the exchange is not
  cached, and a failed, unusable or blank exchange is rejected with no
  fallback.

## Limits

PARALLEL-ISO-1 runs at the frontend interface in this harness. The SOAP send
and the JMS reply transport are not in the loop because the harness boots the
frontend alone; the full-stack interleaving named in section 3 of
`docs/fein-konzept-m4-historie-und-tests.md` still needs the compose stack.
NFR-26 queue-bound exhaustion is not automated; PARALLEL-ISO-1 covers
isolation and routing under load only, and boundary exhaustion remains a
documented accepted limitation unless the human requests an explicit test.

The harness never reads the IdP for retention; the configured bootstrap file
is the only admin identity source under test.
