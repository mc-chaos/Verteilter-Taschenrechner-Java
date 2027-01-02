# Changelog

All notable changes to this project are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
versioning follows [Semantic Versioning](https://semver.org/).
SemVer is binding for every project. Version tags use the format
`v` followed by the version, for example `v1.0.0`.

## [Unreleased]

### Added

- Added the local `otel` MCP configuration for the Java project
  (`scripts/run-otel-mcp.sh`, `cwd: ".."`, legacy protocol; PR #162).
  A signed, read-only GET for the canonical Java root returned HTTP 200,
  a matching response location and `otel=connected`. The user reports
  that both Java roots use `cwd: ".."` and start the MCP cleanly. The
  candidate-worktree GET returned HTTP 200 with a matching location but
  `otel=null`/undetermined. Source-attributed `opencode2 debug config`
  (v2.7.0) shows the candidate file contributes the entry, the base file
  does not, both inherit the same entry from the shared Java-root config,
  and a workspace config adds another OTel-style entry. The shared sources
  contaminate the A/B comparison; candidate runtime status remains
  unresolved. Added `docs/nachweise/TASK-159.md` with sanitized
  configuration and runtime evidence.
- Frontend walking-skeleton slice (TASK-156.3.3): the frontend exposes
  the REST endpoints `POST /api/calculate`,
  `GET /api/results/{correlationId}` and `GET /api/history` without
  authentication, session or owner checks (M4). Input validation
  rejects malformed bodies, non-textual fields, unknown operators,
  non-digit and zero operands and more than 100 digits with `400` and a
  generic `{code, message}` error (`INVALID_REQUEST`,
  `UNKNOWN_OPERATOR`, `INVALID_OPERAND`, `OPERAND_TOO_LONG`) without
  writing. An accepted request gets a UUID correlation ID, a `202`
  response and a one-way SOAP request built with SAAJ to `/ws` carrying
  `correlationId` plus optional W3C `traceparent`/`tracestate` headers.
  Each request opens its own JMS connection, session and
  correlation-ID selector consumer on `calculator.results` before the
  send and waits up to `calculator.reply-timeout` (default `4s`, ENV
  `CALCULATOR_REPLY_TIMEOUT`). Replies are parsed as XML with DTD and
  XXE disabled and a 1 MB cap; a timeout persists a `timeout` row with
  `TIMEOUT` and supersedes an existing row for the correlation ID, late
  or malformed replies are ignored, resolved entries are swept after
  60 s and a failed SOAP send removes the pending entry and writes no
  row. The frontend has only a test copy of the H2 schema
  (`frontend/src/test/resources/schema.sql`); production SQL init stays
  off. `POST /api/calculate` continues an incoming W3C trace as a
  `calculate` server span with the `correlationId` attribute and sends a
  child `soap-send` client span as the SOAP trace headers. The history
  endpoint returns the newest 10 rows with
  `{id,a,b,operator,result,status,correlationId,owner}`; backend, broker
  or H2 outages yield a generic `503`.
- Backend walking-skeleton slice (TASK-156.3.2): one-way SOAP endpoint
  `calculate` at `/ws` serving the hand-maintained WSDL; the contract
  gains `CalculationResponse` and constants for the reply queue,
  operators, W3C trace headers, the `error` flag and the generic error
  codes `INVALID_OPERAND` and `DIVISION_BY_ZERO`. `CalculationService`
  computes with `BigInteger`, truncates integer division toward zero,
  rejects zero operands with `INVALID_OPERAND`, keeps the defensive
  divisor guard with `DIVISION_BY_ZERO` and does not enforce an operand
  length (FR-34). An H2 `calculation` table initialised on startup stores
  `done` and `error` rows with a unique correlation ID and a nullable
  `owner` until M4 authentication; the backend persists before it
  publishes the XML reply `calculationResponse` to the Artemis queue
  `calculator.results` with `JMSCorrelationID`, a boolean `error`
  property and a 4 s TTL. The `calculate` span continues an incoming W3C
  `traceparent`/`tracestate` with the `correlationId` attribute and
  publishes the reply inside the span. SOAP faults stay generic: a
  protocol error before acceptance yields a client fault, an unexpected
  endpoint error a server fault, both without internals and with no
  write or reply on the protocol path. The server SAAJ message factory
  is capped at 1 MB with XXE, parameter-entity and XInclude guards
  covered by tests.
- Shared SOAP contract slice (TASK-156.3.1): `CalculationContract` gains
  `OPERATION = "calculate"` and `CORRELATION_HEADER = "correlationId"`, plus
  the JAXB-annotated DTOs `CalculationRequest` (`a`, `b`, `operator`) and
  `CorrelationHeader`; the hand-maintained WSDL lives at
  `contract/src/main/resources/ws/calculator.wsdl` (namespace
  `urn:mcchaos:calculator`, one-way operation `calculate`, correlation ID as
  SOAP header); `contract/pom.xml` adds `jakarta.xml.bind-api`; unit tests
  cover the constants, the DTOs and the WSDL consistency.
- Restored the `chronicler` and `documenter` agents from the template
  `_tpl_Project` (`abe742`) (TASK-150, TASK-152): native permissions in
  `opencode.jsonc` with default deny and a skill whitelist of ten skills,
  `chronicler` additionally with `context7_*`/`gh_grep_*` and a shell
  limited to `git add*`, `git commit*` and `scripts/backlog.sh*`,
  `documenter` without shell; top-level `agents.documenter` and
  `agents.chronicler` with `skills_add` in `.opencode/oh-my-opencode-slim.json`,
  and the five missing skills added to both presets. Runtime availability of
  `chronicler` and `documenter` depends on a host reload.
- Missing project rules aligned with the template (TASK-151):
  `docs/workflow.md` section 7 now requires approval of the human or a
  majority Council vote before any extension of role or write authority
  (order: table → hook → host permissions), and the new section 9
  "Spec before code" fixes the order specification → contract → test →
  implementation with the spec (or spec delta) named via `--ref`; code
  without a specification is a process finding. `docs/principles.md`
  section 6, `docs/project-start.md` (question catalogue with the two
  language questions, LSP, MCP and skill review status; gates with the spec
  requirement) and `docs/task-management.md` (Definition of Ready item 9 and
  the `--ref` link) carry the same rule. `docs/security.md` section 3 ties
  use of foreign skills to a review entry with the hash from
  `skills-lock.json`.
- Adopted 28 missing template skills byte-identically under
  `.agents/skills/` (89 total) and added `docs/skills-review.md` as the skill
  review register covering all installed skills, listed in `docs/index.md`
  (TASK-150).
- Template alignment of scripts, git hooks and GitHub files (TASK-149):
  added `scripts/backlog-hygiene.sh`, `scripts/check-docs.sh`,
  `scripts/skills-review-check.sh` and
  `scripts/lib/project-start-checks.sh`; `scripts/doctor.sh` runs the new
  advisory checks (skill review, documentation links and anchors, backlog
  hygiene, backlog changes in worktrees, project start) and checks the Java
  environment; added `pre-commit/070-project-start` and
  `pre-commit/080-backlog-worktree`; renamed
  `pre-commit/070-prevent-main-commit` to
  `pre-commit/090-main-commit-guard` (bats test renamed as well). The
  template uv hooks are not adopted (Java/Maven project), and
  `commit-msg/020-role-write-scope` stays in the commit-msg stage because it
  reads the `Role:` trailer. Added `.github/copilot-instructions.md` and
  `.cursorrules`, both pointing to `AGENTS.md`; the PR template name was
  verified. `warden` writes both: `opencode.jsonc` grants the warden host
  permissions for `worktrees/**/.github/**`, `.cursorrules` and
  `worktrees/**/.cursorrules`, and `.cursorrules` is assigned to `warden` in
  `docs/workflow.md` section 7 and in the role hook
  `commit-msg/020-role-write-scope` (TASK-152 B).
- Template alignment (TASK-148): added the English project documents
  `docs/abnahme.md`, `docs/agents.md`,
  `docs/best-practices-code-dokumentation.md`, `docs/communication.md`,
  `docs/post-finish.md` and `docs/threat-model.md`, and the English,
  project-adapted templates under `docs/templates/` (analyse,
  backlog-config.yml, decision, epic, frage, meilensteine, meilenstein, pdr,
  planung, release, spike, story, task, votum); `docs/index.md` lists the new
  documents and templates.
- Local pre-commit guard `pre-commit/090-main-commit-guard` rejects direct
  commits on `main` while merge commits from `git merge` stay allowed, covered
  by a bats test; local `main` is kept in sync with `origin/main` as a
  mandatory checkpoint before a new milestone, and push is part of the normal
  workflow without separate human approval (TASK-147).
- M4 authentication and multi-user operation in the compose stack
  (story 34.7): nginx is the sole HTTPS entry point on port 8443 with
  short-lived step-ca leaf certificates (renewal reloads nginx); sign-in
  happens on the Rauthy IdP login page behind nginx (Authorization Code
  with PKCE, RP-initiated logout, only the required OIDC paths exposed);
  three users (`admin`, `user1`, `user2`) in two roles (`admin`, `user`)
  with per-user history — the `admin` view follows the rule in PDR-001,
  opening of other users' entries follows FR-41/FR-42, and retention
  (newest 10 for `user1`/`user2`, `admin` entries in full) is separate
  from display; service-to-service calls authenticate with per-workload
  audiences, and the browser sends OTLP telemetry with its own
  short-lived audience token through nginx. Operator values stay in the
  unversioned `.operator-env` / `secrets/` trees (names documented in
  `config/operator-env/README.md`, no values in the repository).
- Spring Boot Actuator health endpoints (`GET /actuator/health`, status
  UP) for every service (backend, frontend, operator-service) on internal
  management ports only; they are not routed by nginx or published by
  compose, `info` is not exposed over the web, and the former hand-written
  `/health` controllers are replaced by health indicators (FR-40
  interpretation in `docs/SPECS.md`).
- M4 specification delta (story 34.3) for authentication,
  authorization, multi-user operation, TLS and OTLP protection
  (FR-40 to FR-52, NFR-27 to NFR-29): per-user history from the
  token `sub`, server-side `owner = sub` with a uniform 404 on
  opening, the admin read rule per status (`done` and `error`
  openable by `admin`, `timeout` refused) including the
  2026-12-13 amendment in PDR-001, the `/actuator/health` and
  `/actuator/info` treatment under FR-40 (decided in story 34.5,
  implemented in story 34.7 and recorded as the FR-40 interpretation
  in `docs/SPECS.md`), and the
  stored content of an `error` entry (`result` stays `null`,
  only the generic error code is kept).
- Story 34.5 design: `docs/design-login-and-token-propagation.md`
  fixes login, session, token propagation and role checks;
  `docs/design-per-user-history-and-test-design.md` fixes
  per-user history, the read rule, retention and the test
  design. The human decisions of 2026-12-13 on F6 (the
  frontend writes timeout rows for its own correlation IDs)
  and S6 (the admin union has no outer limit, only the cap
  of ten entries per owner) are incorporated, as are the
  conditions from the Devil and Review gates. Remaining
  open points are routed to stories 34.6 and 34.7.
- Story 34.6 fine concept and task list:
  `docs/fein-konzept-m4-anmeldung-und-token.md` fixes login,
  session, token propagation, OTLP and operation;
  `docs/fein-konzept-m4-historie-und-tests.md` fixes per-user
  history, the read rule, retention and the test design. The
  human decisions of 2026-12-13 are incorporated: an absolute
  session cap of 8 hours (TASK-47), the retention exception
  under Option A (TASK-48), and the user access token staying
  at 3600 seconds with renewal at 1800 seconds of age and
  300 seconds remaining and a stop condition at the absolute
  IdP refresh limit (TASK-54). The bootstrap authenticates
  with a static admin API key; the admin `sub` is configured
  with marker and generation; retention never reads the IdP.
  The provisioner key gets its own UID and mode 0400 and
  cannot be read by nginx. The implementation-ready task
  list for story 34.7 now has 36 tasks, including the new
  34.7.5.6 (frontend SOAP token exchange), 34.7.5.7 (backend
  operator-service token) and 34.7.3.3 (frontend database
  role with a restricted procedure). Final gate state: Test
  PASS in several rounds, the last check (round 6) PASS with
  no open findings over the 36 tasks (0 cycles, all To Do,
  29 leaf tasks with at most 4 acceptance criteria each,
  VC-1 to VC-16 and VC-H1 to VC-H7 fully assigned); Judge
  PASS for all four acceptance criteria of TASK-34.6; Devil
  re-vote Go with S1 to S14 closed; Review re-vote PASS
  without a blocker, F1 closed and the remaining findings
  closed or routed into the tasks as conditions. Open with
  the human: TASK-55 (queue-limits test and the split of
  TASK-34.7.3.2).
- Login and BFF session (TASK-34.7): the frontend (BFF) holds
  the tokens server-side in the `HttpSession`; the browser
  receives only an opaque session cookie and never a token.
  Refresh is serialized per session and follows the session
  clocks (proactive at 1800 s, on-demand below 300 s remaining,
  3600 s idle, 28800 s absolute bounds); a refused refresh, a
  role change or an issuer mismatch destroys the session.
- Token propagation (TASK-34.7): each SOAP call exchanges the
  user access token per call via RFC 8693 for a
  backend-audience token (no caching, no fallback); only the
  exchanged token is sent to the backend, never the original
  user token. Service hops keep their own clients, audiences
  and scopes (ADR-012).
- E2E bridge `scripts/e2e-env.sh` (TASK-34.7): sourcing it (not
  executing it) bridges `secrets/idp/operator.conf` into the
  variables the M4 E2E suites read (`M4_ADMIN_PASSWORD`,
  `M4_USER1_PASSWORD`, `M4_USER2_PASSWORD`,
  `IDP_TEST_PASSWORD`); it never prints a value and sourcing it
  twice yields the same result.
- Separate cleanup client secret (TASK-34.7.14): the cleanup
  job has its own client (`cleanup-job`); its secret lives only
  in `secrets/idp/cleanup.conf`, loaded solely by the cleanup
  service. `scripts/idp-init.sh` migrates a legacy secret kept
  in `frontend.conf` without printing it, so no container can
  read another service's client secret (ADR-012, I3/I7).
- ADR-015 (2026-12-14, TASK-34.7.20): mutual TLS between the
  internal workloads is decided and implemented for all hops:
  frontend-to-backend (SOAP) and backend-to-operator with
  per-workload leaves from the development step-ca
  (`scripts/mtls-init.sh`), and nginx-to-frontend
  (`services/webui/frontend-proxy.conf` proxies
  `https://frontend:8080`; the frontend TLS listener requires
  a client certificate in `application-mtls.yml`; the WebUI
  leaf comes from the renewal daemon).
- M4 acceptance evidence (TASK-34.8):
  `docs/nachweise/TASK-34.8.md` checks every epic criterion
  (TASK-34) against the recorded evidence (224 Maven tests
  green, security suite 19/19, transport E2E 3/3, UI test 1/1,
  mTLS runtime proof in `docs/nachweise/TASK-34.7.20.md`, up to
  commit `491f21c`); epic criterion 6 (all eight stories
  complete and proven) stays open. The captured milestone
  metrics and the open metric fields stand in
  `docs/nachweise/TASK-34.8-metriken.md`, the M4 retro in
  `docs/nachweise/TASK-34.8-retro.md`. Unbacked points are
  marked open, not presented as fulfilled.
- `SECURITY.md` in the repository root with the vulnerability
  reporting and disclosure policy, maintained by the `governance`
  role.
- The approved GitHub workflow set (TASK-66) under
  `.github/workflows/`: dependency-review, shellcheck, markdownlint,
  actionlint, hadolint, scorecard, commitlint, release, coverage and
  lychee; see `docs/quality.md` section 9.
- WebUI JavaScript test gate (TASK-93): the pre-commit hook
  `.githooks/hooks/pre-commit/060-webui-js-tests` runs
  `node --test tests/unit/webui/*.test.mjs` (Node's built-in test
  runner; no package installation needed) and blocks the commit on a
  failing test. Without `node` on `PATH` the hook skips the check
  with a notice; see `docs/testing.md` sections 6 and 9.
- WebUI JavaScript tests in CI (TASK-106): the `CI` workflow
  (`.github/workflows/ci.yml`) sets up Node 22 and runs
  `node --test tests/unit/webui/*.test.mjs` in the `build-test` job.
- OTel collector metrics and logs pipelines (TASK-40.2): the collector
  now exposes metrics and logs pipelines in addition to traces. All three
  signals share the OTLP receiver and the `otlp`, `otlphttp` and `debug`
  exporters, so nginx `/otlp/` covers `/v1/traces`, `/v1/metrics` and
  `/v1/logs` uniformly.
- OTLP export and log correlation for all services (TASK-40.3): backend,
  operator-service and frontend export traces, metrics and logs to one
  collector target; a logback appender forwards log records to the
  OpenTelemetry SDK so entries carry the trace and span IDs from the MDC
  (`OtlpLoggingConfig`); the exporters authenticate with a collector token
  obtained via `client_credentials`, the frontend reuses the browser token
  through `OtlpTokenHolder` / `OtlpTokenController`.
- Restart v2 project scaffold (TASK-156.2): recreated the Maven
  multi-module project with the `contract`, `backend` and `frontend`
  modules (Java 25, Spring Boot 4.2.0, Maven Wrapper 3.10.3). The
  Spring Boot applications expose status-only `/actuator/health` on a
  separate internal management port (FR-40 interpretation: no details
  or info, no `/health` controller). Added a minimal
  `podman-compose.yml` base stack without published host ports and
  unit tests for the contract constants and the health behavior.

### Changed

- Warden host permissions aligned with the role table (TASK-158, Workroot
  TASK-5 follow-up, human approval 2026-12-28): `edit` and `write` for
  `warden` in `opencode.jsonc` cover `skills-lock.json` and the worktree
  paths (`worktrees/**/skills-lock.json`), placed before the closing
  `_tpl_Project` rules; all other permission rules are unchanged. They take
  effect only after a confirmed host reload; until then no runtime claim is
  made. The alignment of the `project-manager-backlog` license field in
  `skills-lock.json` to MIT stays pending because the edit is still
  host-denied in the current session.
- Project skill `project-manager-backlog` refreshed to the backlog CLI
  2.0.4 version from the template `_tpl_Project` (ee06eb6) (TASK-157,
  Workroot TASK-5): adds the `scripts/backlog.sh` wrapper rule for
  worktrees and states that `--ac` values must not contain commas.
- Milestone M6 "Replace SOAP with gRPC" cancelled and superseded by
  Restart v2 (TASK-155, human decision 2026-12-28): TASK-134 to TASK-138
  are closed as superseded without execution; the ADR
  `docs/adr/ADR-016-replace-soap-with-grpc.md` is missing and gRPC is to
  be re-planned later. `docs/PROJECT.md` section 11 reflects the
  cancellation.
- Prover host permissions aligned with the role table (TASK-156.4, human
  approval 2026-12-28): `edit` and `write` for `prover` in `opencode.jsonc`
  cover `tests/**` and `**/src/test/**` including the worktree paths
  (`worktrees/**/tests/**`, `worktrees/**/src/test/**`), replacing the
  `src/tests` typo patterns; all other permission rules are unchanged. The
  change takes effect only after a confirmed host reload.
- Read-only access to the template project `_tpl_Project` for the agents
  configured in `opencode.jsonc` (TASK-154): the `permissions` list of
  `judge`, `orchestrator`, `smith`, `prover`, `warden`, `chronicler` and
  `documenter` now ends with an `external_directory` `allow` and `edit`,
  `write` and `apply_patch` `deny` rules for
  `~/opencode/opencode-slim-test/_tpl_Project/*` (last rule wins). Writing
  to the template project stays blocked and the shell rules are unchanged;
  the effect starts only after a confirmed host reload.
- OMO agent permissions migrated 1:1 (TASK-144): the per-agent
  `permission` blocks from `.opencode/oh-my-opencode-slim.json` now live
  as native `agents.<id>.permissions` in `opencode.jsonc` (agents `judge`,
  `orchestrator`, `smith`, `prover` and `warden`). The `permission` key is
  removed from the plugin config; the ineffective `governance` entry is
  dropped. `scripts/doctor.sh` checks `agents.orchestrator.permissions`.
- Orchestrator backlog access (TASK-142): the orchestrator may run the
  `backlog` CLI, the wrapper `scripts/backlog.sh` and `git log`; role
  `orchestrator` may write `backlog/` through the CLI. The hook
  `.githooks/hooks/commit-msg/020-role-write-scope`, `opencode.jsonc` and
  the role rules in `docs/workflow.md`, `docs/quality.md` and
  `docs/task-management.md` are aligned.
- Security documentation completed for the M4 acceptance (TASK-40.12):
  `docs/architecture.md` gains an infrastructure view and a services
  view; the new `docs/security-architecture.md` describes the security
  architecture of every component and a threat model for WebUI/nginx,
  frontend, backend, operator services, H2, Artemis and the OTel
  collector, with the IdP, step-ca and cleanup job as supporting
  components and uniquely labelled residual risks. `docs/index.md`
  links the new document.
- Documentation completed for the M4 acceptance (TASK-40.11):
  `docs/architecture.md` now holds the C4 context, the
  container/component table, the data model, the interfaces, the
  deployment and the cross-cutting concerns; `docs/testing.md` names the
  project's test locations, tools and commands and states that no
  coverage threshold is enforced; `docs/observability.md` names the
  concrete compose commands for the collector;
  `docs/robotframework-atdd.md` describes the real Robot Framework
  suites; `docs/index.md` links all documents under `docs/` (the ADRs
  and PDRs through their READMEs) and describes the existing backlog;
  `docs/PROJECT.md` reflects the milestone state through M5, the
  existing GitHub repository and the concept approved on 2026-12-11.
- WebUI JavaScript test gate (`.githooks/hooks/pre-commit/060-webui-js-tests`,
  TASK-106): the hook runs only when the staged change touches
  `services/webui/**` or `tests/unit/webui/**`, and tests the index state
  exported with `git checkout-index` into a scratch directory instead of
  the working tree, so an unstaged edit cannot make a commit green. Node
  older than 18 (required by `node --test`) is rejected.
- WebUI JavaScript test gate hardened (TASK-118): the hook now reads staged
  paths NUL separated, also gates typechange (T) and unmerged (U) entries,
  blocks on a failing git query instead of skipping, rejects staged WebUI
  source without any test file in the index, and runs every indexed
  `tests/unit/webui/**/*.test.mjs` including nested files. A new bats suite
  `tests/unit/webui-js-gate.bats` pins these bypasses with positive
  controls; `docs/quality.md` and `docs/testing.md` describe the behavior.
- Every question, decision or approval item for the human is
  created as a backlog task assigned to `Mensch`.
- The trigger for `create codemap` is documented as on demand.
- the secret scan hook uses a gitleaks configuration that
  allowlists the generated codemap state
- TASK-60 decision (human, 2026-12-14) documented in
  `docs/fein-konzept-m4-anmeldung-und-token.md` (section 2.4):
  the proof of silent refresh stays at unit/BFF level
  (34.7.6.1, VC-1); the browser end-to-end proof
  AUTH-REFRESH-CC (34.7.10.2) is dropped and documented
  as dropped. Framing: configured IdP access-token
  lifetime 3600 s and refresh-token `nbf = iat + 2520 s`
  against the 1800 s proactive refresh threshold. No
  lifetime, threshold or project IdP configuration change
  is decided by this entry.
- Restart v2 reset (TASK-156.1): CI workflows are secured for the reset
  state. README and `docs/PROJECT.md` announce the reset and restart from
  `docs/SPECS.md`.

### Removed

- The advanced CodeQL workflow (`.github/workflows/codeql.yml`, TASK-67):
  it ran next to GitHub's default setup, so GitHub rejected the workflow
  SARIF uploads and every Analyze check failed on every pull request. The
  default setup stays active.
- Restart v2 reset (TASK-156.1, Workroot TASK-2, 2026-12-28): removed the
  calculator software artifacts, including `backend/`, `frontend/`,
  `contract/`, `operator-service`, `services/`, `tests/`, runtime scripts
  and configuration, the container stack and build files. Documentation,
  ADRs, PDRs, README, AGENTS.md, workflow, pipeline and backlog remain.
  Development restarts from `docs/SPECS.md`.

### Fixed

- DevSkim workflow ignores `skills-lock.json` in addition to the existing
  `.git` and `bin` ignore globs, removing the false-positive DS173237 alerts
  on lockfile hashes while secret detection stays active across the rest of
  the repository (TASK-153).
- Commitlint ignores Dependabot commits (`Signed-off-by: dependabot[bot]`),
  so Dependabot pull requests whose generated bodies exceed the commit
  body line length pass the Commitlint workflow while project commits stay
  checked (`config/commitlintrc.mjs`, TASK-145).
- SPECS.md section 9 traceability: mapped five previously unlisted
  requirements to criteria and listed the rest as not tied to a
  criterion.
- the role-write-scope hook matches its role path patterns
  literally instead of pathname-expanding them, so nested codemap
  paths are accepted for Role: orchestrator
- BFF role-change check on refresh (`BffSessionService.rolesChanged`,
  TASK-69): an unreadable refreshed access token (opaque, JWE or
  otherwise not a readable JWT) now counts as a role change and
  destroys the session (401, new sign-in required) instead of being
  treated as unchanged with stale roles kept; readable tokens are
  still compared by their role set.
- BFF token refresh on transient IdP errors
  (`BffSessionService.ensureFresh`, TASK-72): a failed refresh now
  destroys the BFF session only on `invalid_grant`; transient IdP
  errors (I/O, 5xx or another OAuth2 error code) leave the session
  and its tokens unchanged (state `ACTIVE`) instead of forcing a
  new sign-in.
- BFF session lock across the IdP refresh call
  (`BffSessionService.ensureFresh`, TASK-78): the session lock is no
  longer held while the IdP is called. An in-flight marker allows
  only one refresh per session; its result is applied under the
  lock after the IdP returns, and a second request of the same
  session is served with the current tokens instead of waiting.
- Hard deadline for the IdP token request
  (`HttpTokenRefreshClient`, TASK-78): one token request is bounded
  to 5 seconds. A timeout is a transient error and keeps the
  session and its tokens, as in TASK-72.
- BFF handling of an already invalidated `HttpSession`
  (`BffSessionService.load` / `endSession` and `BffSessionFilter`,
  TASK-77): `load` returns `null` when reading an invalidated
  session raises `IllegalStateException`, and `endSession` no longer
  fails where a concurrent logout or the container already ended
  the session: the `IllegalStateException` from calling
  `invalidate()` on the already invalidated session is caught.
  The filter detects such a session via
  `BffSessionService.isInvalidated` and answers 401 without
  continuing the filter chain.
- IdP trusted proxies now have a single source (TASK-73):
  `TRUSTED_PROXIES=10.89.0.0/16` in the `idp` service in
  `podman-compose.yml` is the only effective value; the contradictory
  `trusted_proxies` entry (`10.89.0.0/24`) in `config/idp/rauthy.cfg`
  is replaced by a comment pointing to that source (Rauthy's
  environment overrides the config file, and rootless podman assigns
  each compose project a /24 out of the 10.89.0.0/16 pool).
- Missing or invalid correlation header in the backend SOAP endpoint
  (`CalculationEndpoint`, TASK-76): a request without a correlation
  header, or with an empty one, is now rejected with a defined
  SOAP client fault (`MissingCorrelationIdException`,
  `FaultCode.CLIENT`, reason "The correlation header is missing
  or empty") instead of an unhandled SOAP fault. A correlation
  header longer than 255 characters or not in UUID form is
  likewise rejected with a defined SOAP client fault
  (`InvalidCorrelationIdException`, `FaultCode.CLIENT`, reason
  "The correlation header is not a valid UUID"). In the production
  resolver chain, `SoapFaultAnnotationExceptionResolver` takes
  precedence over `SimpleSoapExceptionResolver`, so the annotated
  client faults above are produced as declared. Nothing is stored
  and no reply is published; the repository and reply publisher
  paths are unchanged.
- WebUI result polling and history refresh on an expired session
  (`services/webui/app.js`, TASK-74): a 401 from `/api/results/{id}`
  now stops the polling loop at once and a 401 from `/api/history`
  ends the history refresh; both show the signed-out state and lead
  back to sign-in instead of continuing to poll until the timeout
  or silently ignoring the expired session.
- markdownlint findings in the documentation (TASK-66): the lint
  findings reported by the new `markdownlint.yml` workflow are fixed
  in the Markdown files under `docs/`.
- shellcheck findings in `scripts/demo.sh` (TASK-66): unused
  variables are removed, so the script passes the ShellCheck check
  of the new `shellcheck.yml` workflow.
- Container tmpfs mounts in `podman-compose.yml` (TASK-99):
  every `/tmp` mount is now explicitly
  `/tmp:rw,nosuid,nodev,mode=1777` instead of relying on the
  engine default for a plain `/tmp` mount; without that mode a
  container restart crashed because the non-root workload could
  not write its temporary files. Code execution from `/tmp`
  stays at the engine default (allowed) on purpose: the Java
  services may extract native libraries to `/tmp` and load
  them from there, and a `noexec` lock could not be verified
  without a full-stack test. The `/run/secrets` mounts where
  present use `/run/secrets:rw,nosuid,nodev,noexec,mode=755`.
- markdownlint findings in the review reports (TASK-98): the
  `review/**` exclusion in `markdownlint.yml` is removed and the
  reports are made markdownlint-conform.
- BFF filter answers 401 when the session vanished during refresh
  (`BffSessionFilter`, `BffSessionService.ensureFresh`, TASK-84):
  `ABSENT` is now treated like `DESTROYED`; a request whose session
  disappears during the refresh no longer continues the filter chain
  with the SecurityContext loaded from the dead session.
- BFF refresh discard on a replaced session
  (`BffSessionService.ensureFresh`, TASK-85): on `invalid_grant` the
  stored session is re-read and destroyed only if it is still the one
  that started the refresh; if a parallel sign-in replaced it meanwhile,
  the fresh session stays untouched and the result is `ACTIVE`.
- SOAP token provider treats an invalidated session as absent
  (`SecurityContextUserTokenProvider`, TASK-88): reading the BFF
  session from an invalidated `HttpSession` now counts as an absent
  session and throws the defined `TokenExchangeException` instead
  of the raw `IllegalStateException`. The endpoint's HTTP
  behaviour is unchanged: `CalculationController` maps both
  exceptions (as `RuntimeException`) to 503.
- BFF filter distinguishes an invalidated session from an absent one
  (`BffSessionFilter`, TASK-89): when `load` finds no BFF session,
  the filter probes `isInvalidated` and answers 401 without
  continuing the filter chain if the session was invalidated
  between the lookup and the read; a merely absent session still
  continues. Previously the request could continue with a
  SecurityContext from the dead session or fail with 500.
- IdP proxy overwrites client-supplied `X-Forwarded-For`
  (`services/webui/idp-proxy.conf`, TASK-90): nginx sets the header
  to `$remote_addr` instead of appending with
  `$proxy_add_x_forwarded_for`, so a forged client address no
  longer reaches the IdP; nginx is the only proxy in front of it.
- WebUI sign-out cleanup (`services/webui/app.js`, TASK-94): the
  WebUI now clears the result area and the history table on
  sign-out, so the previous user's visible results and history
  rows do not remain in the signed-out view.
- BFF filter decides the session state exhaustively
  (`BffSessionFilter`, TASK-100): the `ensureFresh` result is now
  evaluated with a switch expression without a default branch
  (`ACTIVE`/`REFRESHED` usable, `DESTROYED`/`ABSENT` rejected with
  401). A future `State` constant therefore fails compilation
  instead of slipping through fail-open; behaviour for the current
  states is unchanged. The filter test now drives the real refresh
  invalidation path and adds an active-session positive control.
- BFF session locking on the session identity
  (`BffSessionService`, TASK-101): the session lock and the
  in-flight marker are now selected by the `HttpSession` object
  identity instead of its id, so a `changeSessionId()` rotation
  keeps the same lock for the whole session. `store` (login) and
  `endSession` (logout) now run under that lock, and the
  `invalid_grant` catch re-checks the record under the lock
  before destroying it: a record already gone reports `ABSENT`
  instead of invalidating a possibly replaced session, and a
  record replaced by a parallel login stays untouched (`ACTIVE`).
- BFF session probe under the session lock
  (`BffSessionService`, TASK-103): `isInvalidated` now reads the
  session under the same lock as `store`, so a parallel login
  cannot slip between the read and the decision. When `ensureFresh`
  finds no BFF record, it probes the session under that lock and
  reports an invalidated session as `DESTROYED` instead of `ABSENT`.
  A session that this service ended itself via `destroy` is
  remembered in a bounded one-slot-per-lock-stripe memory and
  reported as `ABSENT` to the next request; a stripe collision can
  only swap the two reports, and both end the request. The tests pin
  the invalidated and the absent path and prove that a store cannot
  interleave with the probe read (`BffSessionFilterProbeRaceTest`,
  `BffSessionServiceTest`).
- WebUI sign-out form reset and stale responses
  (`services/webui/app.js`, TASK-107): sign-out now also clears
  the calculator form (both operands, the operator and the CSRF
  field), and an epoch counter drops in-flight calculation and
  history responses once the session ended, so a late answer can
  no longer refill the result area or the history table of the
  previous session.
- BFF replaced session state (`BffSessionService.ensureFresh`,
  `BffSessionFilter`, TASK-109): a refresh whose session record was
  replaced by a parallel login now reports `REPLACED` instead of
  `ACTIVE`. The filter rejects the request with 401 but does not
  invalidate the `HttpSession`, so the new login's session survives;
  previously the request could continue the filter chain with the
  SecurityContext loaded from the old session. The state switch in the
  filter stays exhaustive over the enum.
- BFF ended-session tracking (`BffSessionService`, TASK-112): the
  ended-session memory now holds the session only through a
  `WeakReference`, so an invalidated session with its access and
  refresh tokens is no longer kept alive until process end. A session
  is remembered only when this service invalidated it: `destroy` and
  `endSession` register the session after a successful `invalidate()`,
  and an `IllegalStateException` (the container or a concurrent
  logout ended it first) reports `DESTROYED` instead of marking it as
  service-ended. A follow-up request for a session this service ended
  therefore reports `ABSENT` consistently.
- Gaps in the WebUI sign-out epoch guard (`services/webui/app.js`,
  TASK-120): a sign-out is now complete even when a request is in
  flight. `showSignedIn` re-checks `signedIn` and the epoch after
  loading the CSRF token and does not restart polling or load the
  history of the ended session otherwise; `loadCsrf` discards a late
  answer after an epoch change and stores the token only while the
  session is signed in; the sign-out submit bumps the epoch itself, so
  in-flight answers are invalidated even if the navigation away from
  the page never happens; and the session poll callback drops an
  answer of the previous session instead of signing out the next one.

### Security

- SOAP client XML parsing hardening (`SaajSoapMessageFactory` in
  `SoapClientConfig`, TASK-71): the message factory now sets an
  explicit maximum message size of 1 MB (`maxMessageSize`), so a SOAP
  message above that bound is rejected instead of relying on the
  dependency default. DTD and entity processing remain disabled
  inside SAAJ (spring-ws 5.1.0 exposes no setter for those parser
  flags); guard tests cover XXE via an external general entity, an
  external DTD, entity expansion (Billion Laughs) and the size limit,
  with a benign small message as the acceptance control
  (`SoapClientConfigXxeTest`,
  `SoapClientConfigMaxMessageSizeTest`).
- SOAP server XML parsing hardening (`SaajSoapMessageFactory` in
  `WebServiceConfig`, TASK-95): the backend now uses an explicit
  server-side message factory with a maximum message size of 1 MB
  (`DataSize.ofMegabytes(1)`) instead of the 10 MB framework default,
  so a SOAP message above that bound is rejected; SAAJ already
  refuses DOCTYPE declarations and external entities. Guard tests
  against the factory from the real Spring context cover the size
  limit, XXE via an external general entity rejected without leaking
  the referenced file content into the error, and a small SOAP 1.1
  message as the acceptance control
  (`WebServiceConfigMessageFactoryTest`).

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
- Gate chain with a documentation gate (chronicler updates
  README/CHANGELOG/docs).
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
- M4 rough concept for authentication and authorization
  (`docs/concept-authentication.md`): decided scope (real multi-user,
  per-user history, two roles and three users, IdP login page, TLS via
  step-ca) and security invariants I1 to I8.
- IdP spike against Rauthy with evidence (TASK-34.1.1.3,
  TASK-34.1.1.4): `roles` claim in the access token,
  `client_credentials` verifiable offline via JWKS, Authorization
  Code with PKCE (S256) and RP-initiated logout proven.
- PDR-001 (`docs/pdr/PDR-001-multi-user-roles-and-per-user-history.md`,
  accepted): the human's decisions of 2026-12-12 on multi-user
  operation, admin visibility, per-user history depth (FR-29/FR-31
  unchanged), silent telemetry dropping without a valid token, and
  RP-initiated logout with silent token refresh. Also decided on
  2026-12-12 (Devil-gate conditions C1 to C3): the admin view is the
  union of the newest 10 entries per user (up to 30 rows; FR-15 and
  FR-18 change in story 34.3); `admin` may open other users' normal
  results but not their timeout entries; existing ownerless M1-M3
  entries are assigned to the admin user.
- Story 34.4 ADRs, all `accepted`:
  - ADR-010: Rauthy 0.38.3 in compose is the IdP and its login
    page is the sign-in page; the Keycloak comparison rests on
    research only and Kanidm is rejected as outdated.
  - ADR-011: step-ca runs as its own container with a JWK
    provisioner without ACME and leaf certificates of about
    24 hours; renewal reloads nginx, which terminates TLS
    on port 8443.
  - ADR-012: each workload gets its own client, audience
    and smallest scope; the frontend exchanges the user
    token preserving `sub` for one with the backend
    audience, and service tokens without `sub` are rejected
    on user read paths.
  - ADR-013: the browser-side session anchor is an
    HttpOnly, Secure and SameSite cookie, with no refresh
    token in `localStorage`, the access token in memory
    only and RP-initiated logout; the concrete session
    store is decided in story 34.5.
  - ADR-014: the collector `oidcauthextension` protects
    the OTLP endpoint against the IdP JWKS with its own
    audience, and telemetry without a valid token is
    silently dropped; ADR-006 is superseded by ADR-014.
  - Spike TASK-34.4.6: RS256 per client is verified by
    Spring Security 7.2 without a custom decoder when
    `iss`, `exp`, `aud` and `typ` are checked explicitly;
    EdDSA requires a custom decoder.
  - Spike TASK-34.4.7: the collector extension checks the
    audience but no scope; a missing token yields HTTP
    401 while the calculation is unaffected, and the
    accepted-spans metric makes the gap visible in tests.
  - Spike TASK-34.4.8: the RFC 8693 exchange preserves
    `sub`, carries the backend audience and `typ: at+jwt`
    and verifies offline via JWKS; exchanging a service
    token keeps `sub` absent.
  - Human decisions of 2026-12-12: the OTLP endpoint is
    machine-to-machine communication without a client
    scope, requiring a valid token for its own audience;
    the concrete session store belongs to story 34.5;
    rejection of a token without `sub` on a product read
    path is anchored in story 34.7.

### Removed

- ATDD example under `examples/atdd-pricing/` (Robot Framework) with its own
  `pyproject.toml` and `uv.lock`.

### Changed

- Hooks hardened: Bash-4.4 gate for `020-hygiene` and
  `commit-msg/020-role-write-scope`, temporary files under
  `.tmp/`, backup of foreign hooks before replacement,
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
  instead of the earlier placeholder name. The previous value was
  not a valid package name under PEP 508, so `uv` aborted on every
  project-reading call — even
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
