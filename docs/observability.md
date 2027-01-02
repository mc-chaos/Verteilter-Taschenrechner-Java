# Observability concept

[README](../README.md) → [docs/index.md](index.md) → **observability.md**

## 1. Purpose and scope

This document sets out binding rules for how a project makes runtime behavior
observable and uses telemetry for operation, debugging and tests. It
supplements the [documentation index](index.md). The concrete selection of
signals, export path, backend and responsible parties is recorded in the
[architecture documentation](architecture.md).

## 2. The three signals

### Traces

Traces answer which steps a flow ran through, how they relate and where time
or errors accumulated. Traces are mandatory when a relevant flow crosses
several components or external interfaces and cannot be investigated reliably
without flow context.

### Metrics

Metrics answer how quantities, rates and runtimes develop over time. Examples
are error frequency and response time. They are mandatory when a project must
assess availability, capacity or agreed service objectives or react promptly
to relevant deviations.

### Logs

Logs answer which concrete event or error occurred and which permissible
context information is relevant for it. Structured logs are mandatory for
components with runtime behavior that operation or debugging must trace.

The project decision may supplement or justifiedly restrict signals. Mandatory
signals and responsibilities must be recorded traceably; the signal types do
not replace each other.

## 3. Instrumentation obligation

New components with an external interface are instrumented from project start.
The instrumentation must make the signals and error states relevant to the
respective flow recognizable, without exposing confidential content.

No signal remains without a named responsible role or person. Responsibility
for creation, export, maintenance and reaction is recorded in the
architecture documentation or an operations documentation linked there.

## 4. Standard and export path

OpenTelemetry is the standard for creation and export of telemetry; OTLP is
the intended export path. A collector serves as a decoupling point between
instrumented components and downstream systems. It allows configuring export
targets and processing independently of the application.

Backends are optional and decided per project. Examples are a system for
trace search, a metric platform or a log search service. **No particular
backend is mandatory.** Chosen signals, export path, backend and responsible
parties are entered in `docs/architecture.md`.

## 5. Structured logs

Every structured log entry contains at least:

- timestamp,
- level,
- component,
- correlation ID.

Secrets and personal data must not be written to logs. Error context is
limited to the information required for diagnosis and operation that is
released. If a value could be confidential, it is not logged.

## 6. Correlation

Trace ID and correlation ID connect events across components. Logs contain
the associated trace ID when a trace exists. Metrics are also made correlatable
with the flow, for example via a trace context or metric exemplars. Trace IDs
should not be used as high-cardinality metric dimensions for this.

Correlation must make it possible to assign an error in logs and metrics to a
flow without transmitting unnecessary or personal data.

The current source does not configure a custom OpenTelemetry logback appender
in the backend or frontend. This document therefore makes no claim that
application log records are exported with trace or span IDs.

The backend applies the same rule to the SOAP hop: `calculate` reads the
optional W3C `traceparent` and `tracestate` SOAP headers, continues the
incoming trace as a server span named `calculate` with the `correlationId`
attribute, and persists and publishes the Artemis reply inside that span.
Without a valid `traceparent` the span starts a new trace
(`TracePropagationIntegrationTest`).

In the Restart v2 frontend skeleton the REST-to-SOAP hop continues the
trace: `POST /api/calculate` reads optional W3C `traceparent` and
`tracestate` HTTP headers, continues the trace as a server span named
`calculate` with the `correlationId` attribute, and sends the child
client span `soap-send` as SOAP `traceparent`/`tracestate` headers.
Without a valid incoming `traceparent` the frontend span starts a new
trace (`TracePropagationIntegrationTest`). The per-request JMS reply
consumer runs on its own thread without a dedicated span, persists a
`timeout` row on expiry and logs reply failures at debug level.

## 7. Observability-driven testing

Observability-driven testing treats produced telemetry as a test quantity.
Such tests are only useful once the instrumentation to be tested and the
collector are set up.

### Metrics and logs as test output

A test runs a defined flow, reads the metrics and logs exported for it and
checks expectations relevant to the domain. Example: a test triggers an
invalid request and checks that the expected error metric was incremented and
that a structured log entry with matching component and correlation ID
exists.

### Trace-based testing

A test runs a flow and checks the produced trace for expected sections,
status and connection. Example: a test runs a request through two components
and checks that the trace contains both sections, that they are assigned to
the same flow ID and that an intentionally triggered error is visible as an
error status.

Both examples are tool-neutral. A project defines how test runs isolate,
retrieve and clean up telemetry after the test.

## 8. Local debug and test stack

For local debugging or telemetry tests a project may run a local collector
and optionally a backend. The collector receives the telemetry over the
intended export path and forwards it to a local backend or a controlled test
receiver. The backend remains optional.

The project documents the start, configuration, access and shutdown of this
stack with its chosen tools. Podman or Docker can serve as runtime, but are
not a prerequisite. In this project the collector runs as part of the compose
stack:

```bash
# after loading the operator values (README "Getting started")
./scripts/compose-up.sh up -d
podman compose -f podman-compose.yml logs -f otel-collector
./scripts/compose-up.sh down
```

The former collector configuration, `config/otel-collector.yaml`, was
removed in Restart v2. In the previous setup, the backend was a compose
service and needed no separate start.

The backend and operator-service OTLP exporters authenticate against the
collector with a short-lived bearer token acquired by `client_credentials`
for the `otlp-collector` audience (`OtlpExporterAuthConfig`); the frontend
reuses the browser token minted at `POST /api/otlp-token` through
`OtlpTokenHolder`. Without a valid token the collector drops the telemetry.

### OpenCode MCP access

PR #162 adds a local `otel` MCP server to the Java project's root
`opencode.jsonc`, using `scripts/run-otel-mcp.sh`, `cwd: ".."` and the
legacy protocol. The user reports that both Java roots use this working
directory and start the MCP cleanly.

Machine-verified runtime evidence is narrower: a signed, read-only GET for
the canonical Java root returned HTTP 200, a response location matching
that root, and `otel=connected`. Separately, the candidate-worktree GET
returned HTTP 200 with a matching location, but its `otel` status was
`null`/not determined; this does not mean disconnected. Source-attributed
`opencode2 debug config` output on candidate HEAD
`7411237229ab1ccb817332cd926c9edc6d099e21` (OpenCode v2.7.0; exit 0 for
each source) shows that the candidate's direct `opencode.jsonc` contributes
the local `otel` server (`scripts/run-otel-mcp.sh`, `cwd: ".."`, legacy
protocol), while the base worktree's direct `opencode.jsonc` has no such
entry. Both worktrees also inherit the same entry from the shared Java-root
`opencode.jsonc`; workspace `.opencode/opencode.json` supplies an additional
OTel-style entry. These shared sources contaminate an overall A/B config
comparison. This corrects the earlier aggregate filter result, which lost
source attribution and incorrectly reported the candidate entry absent.
Source-attributed configuration output does not establish which entry
resolves for a live connection or explain the candidate GET's `otel=null`
result. The user's report that both roots start cleanly remains separate from
machine evidence. No `mcp list`, MCP launch, service/API runtime test, or
behavior red/green test has been performed; candidate runtime status remains
unresolved. See the
[TASK-159 configuration and runtime evidence](nachweise/TASK-159.md).

## 9. SLOs and alerts

A project should define service objectives (SLOs) once availability,
latency or reliability must be assessed bindingly for users or operation. An
SLO names measurement, target, observation period and responsibility.

Every alert names a responsible reaction and the next action step. An alert
without a named reaction is worthless and should not count as operational
safeguard.

## 10. Evidence in the gates

Before a merge it is proven that:

- new components with an external interface are instrumented per section 3,
- logs contain no secrets or personal data,
- telemetry is evaluated in tests when the task requires it,
- the checks required for the task succeeded.

The evidence contains the executed commands, exit codes and relevant output or
a permanent reference to the result. The general gate evidence stands in
[Project start](project-start.md#6-task-completion-and-evidence); test
conventions and test evidence are described by the
[test concept](testing.md).
