# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
versioning follows [Semantic Versioning](https://semver.org/).
SemVer is binding for every project. Version tags use the format
`v` followed by the version, for example `v{{version}}`.

## [Unreleased]

### Added

- Spring Boot Actuator health endpoints (`GET /actuator/health`, status UP)
  for every service (backend, frontend, operator-service); only `health`
  and `info` are exposed. The hand-written `/health` controllers remain.
- `SECURITY.md` in the repository root with the vulnerability reporting and disclosure policy, maintained by the `governance` role.

### Changed

- Every question, decision or approval item for the human is created as a backlog task assigned to `Mensch`.
- The trigger for `create codemap` is documented as on demand.
- the secret scan hook uses a gitleaks configuration that allowlists the generated codemap state

### Fixed

- SPECS.md section 9 traceability: mapped five previously unlisted requirements
  to criteria and listed the rest as not tied to a criterion.
- the role-write-scope hook matches its role path patterns literally instead of pathname-expanding them, so nested codemap paths are accepted for Role: orchestrator

## [1.0.0] - 2026-12-12

### Added

- Obligation to clarify before project start: questions about tools and
  versions are asked instead of assumed; missing tools are reported instead
  of replaced, and open questions block the start.
- M0 foundation: concept, specification, ADRs, workflow, CI and the
  jlink/scratch spike.
- M1.1 multi-module skeleton (contract, backend, frontend) and the podman
  compose stack.
- M1.2 walking skeleton: SOAP backend, H2, Artemis, REST frontend, WebUI,
  E2E tests, OTLP and trace propagation.
- M1.3 breadth: all four operators on BigInteger, negative operands, truncating
  integer division, null-operand rejection, 100-digit limit, server timeout
  display (DE/EN), and the cleanup CLI (keep last 10 rows).
- Cleanup CLI manual job: `java -jar frontend.jar cleanup [--apply]` keeps the
  newest 10 calculation rows in H2; dry-run by default, `--apply` asks for
  confirmation before deleting.
- Reply-consumer hardening (F5) and 43 JUnit tests (backend 18, frontend 25).
- English unification of all project materials (docs, README, CHANGELOG,
  AGENTS.md, tests, scripts).
- Gate chain with a documentation gate (chronicler updates README/CHANGELOG/docs).
- Milestone order rule: a new milestone starts only after the previous one
  is fully finished.
- Correlation id tagged on the frontend span (`correlationId` and
  `correlation.id`).
- Trace-propagation proof: `tests/observability/trace_propagation.sh`
  verifies one request yields one trace spanning frontend and backend, with
  the correlation id as a span attribute and distinct span ids per service.
- End-to-end demo smoke script `scripts/demo.sh`: posts add/sub/mul/div,
  negatives, truncation, a 40-digit operand, a zero result and error cases,
  polls each result and prints the last 10 history rows.
- M3 operator microservices: four stateless operator services
  (add, sub, mul, div) served from one image selected by
  `CALCULATOR_OPERATOR`, with error-code parity with the local path.
- M3 backend router: `Calculator` dispatch seam routes to operator services
  over HTTP/JSON (1 s timeout), selected by `CALCULATOR_DISPATCH=remote|local`.
- 59 JUnit tests (backend + operator service), `scripts/demo.sh` and
  `tests/observability/trace_propagation.sh` green.

### Removed

- ATDD example under `examples/atdd-pricing/` (Robot Framework) with its own
  `pyproject.toml` and `uv.lock`.

### Changed

- Hooks hardened: Bash-4.4 gate for `020-hygiene` and `commit-msg/020-role-write-scope`,
  temporary files under `.tmp/`, backup of foreign hooks before replacement,
  derivation of hook types from existing directories and verification of the
  installed entries.
- Write paths of `smith` and `warden` extended and writing manifests under
  `tests/` blocked for `prover`; `pre-push/010` additionally allows
  `backlog/<YYYY-MM-DD>` as a branch pattern.
- Hook documentation corrected and the backlog flow via the daily branch
  added to the workflow and task-management documentation.
- OTel collector debug exporter verbosity raised from `basic` to
  `detailed`.

### Fixed

- WebUI result polling now URL-encodes the correlation ID (F1).
- The model configuration validator now also considers Marketplace and
  user-defined agents. Agents without a model are reported as a warning;
  `--strict` makes the validator exit with status 1 only when an agent has
  no model. Other warnings do not block; without `--strict` the status is 0.
- The root `pyproject.toml` carries a valid placeholder name (`projektname`)
  instead of `{{project_name}}`. The previous value was not a valid package
  name under PEP 508, so `uv` aborted on every project-reading call — even
  in subprojects such as `examples/atdd-pricing`, because it reads the root
  `pyproject.toml`.
- Cleanup CLI: non-interactive `--apply` now fails fast (exit 2) instead of
  waiting for input; rollback errors are added as suppressed to the original
  SQLException instead of masking it.
- nginx now derives a 16-hex W3C span id (parent id) from `$request_id`
  via a `map`, replacing the rejected 32-hex parent id in the injected
  `traceparent`.

<!-- This project adds its comparison links here once it has a remote:
    [Unreleased]: https://example.com/compare/v1.0.0...HEAD -->