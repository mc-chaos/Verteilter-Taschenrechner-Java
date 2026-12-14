# M4 API, migration, read-rule and retention tests

Automated checks for TASK-34.7.10.1: MIG, READ, HIST, RET, the TASK-48
retention decision, API-4, API-5, VC-13 and a VC-1 counter-check.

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

The harness never reads the IdP for retention; the configured bootstrap file
is the only admin identity source under test.
