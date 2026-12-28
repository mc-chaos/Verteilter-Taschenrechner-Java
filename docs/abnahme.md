# Acceptance catalogue

[README](../README.md) → [docs/index.md](index.md) → **abnahme.md**

This catalogue is the project-specific acceptance catalogue for the
Distributed Calculator. It names the criteria against which the project is
accepted and fills the generic template parameters with the values of this
repository. In addition, the [test concept](testing.md) applies for selecting,
running and evidencing tests, and the [threat model](threat-model.md) for
security assessment of all architecture components.

## AB1 – Functional end-to-end runs

- **AB1.1** Each function of the domain has an end-to-end run through the
  WebUI and the REST API (for example via Robot Framework with Browser Library
  and RESTinstance): the four basic operations `add`, `sub`, `mul` and `div`.
  The operands are whole numbers (BigInteger) with at most 100 digits; zero is
  not a valid operand and division truncates toward zero. For randomised runs
  the seed is documented.
- **AB1.2** Per run: open `https://localhost:8443`, sign in on the Rauthy
  login page as `user1` (or as `admin` for admin scenarios), trigger the
  operation, display the result and check the per-user history.
- **AB1.3** The expected result is computed independently and compared with the
  actual result.
- **AB1.4** Evidence per run: inputs, expected/actual result, correlation ID
  and trace ID (from the `traceparent` meta tag).

## AB2 – Trace and context propagation

- **AB2.1** Exactly one trace per complete calculation run across the chain
  Browser/WebUI → nginx (`webui`) → frontend → backend → operator service,
  including the export path through the OTel Collector to `otel-tui` and
  `otel-mcp` on the host.
- **AB2.2** The trace ID is embedded in the initial HTML response by nginx as
  `<meta name="traceparent" content="00-<trace-id>-<span-id>-01">` in the
  `<head>`; the browser JavaScript reads it (`services/webui/otel.js`) and
  attaches it as the `traceparent` header to its API requests.
- **AB2.3** Every request of the static WebUI (`services/webui/`) runs under
  this trace ID for the current calculation round.
- **AB2.4** A new calculation round rotates the trace ID in the WebUI (see
  `services/webui/app.js` and `services/webui/otel.js`); afterwards no request
  carries the old ID.
- **AB2.5** The trace is complete: all spans are connected, there are no
  orphans and no break between the components. The frontend and backend spans
  carry the correlation ID and have distinct span IDs.

## AB3 – Observability

- **AB3.1** Traces, metrics and logs are captured and exported via OTLP. The
  browser sends to `/otlp/` through nginx with a short-lived token; the Java
  services export with their own bearer token for the `otlp-collector`
  audience; the OTel Collector exports to `otel-tui` and `otel-mcp`.
- **AB3.2** Business metrics: `calculator.operations` counts calculations per
  operation (`add`, `sub`, `mul`, `div`, `unknown`) and
  `calculator.operation.duration` records the duration with a percentile
  histogram, so p50, p95 and p99 can be derived downstream.
- **AB3.3** Health metrics: `health.status` gauges on the frontend, backend and
  operator services; `GET /actuator/health` on each service's internal
  management port (`{"status":"UP"}`, not routed by nginx and not published by
  compose). Compose health checks exist for the IdP, step-ca and the
  readiness gates `db-init-gate` and `idp-bootstrap-gate`; H2, Artemis and the
  OTel Collector have no own HTTP health endpoint (startup ordering runs via
  the readiness gates).
- **AB3.4** Performance metrics of the infrastructure components: nginx
  counters from the internal `stub_status` endpoint on port 8081, scraped by
  the collector's `nginx` receiver and converted to OTLP metrics, and the OTel
  Collector's internal metrics on its internal port 8888.
- **AB3.5** Logs and metrics are correlated with the trace via trace ID and
  span ID (OpenTelemetry logback appender in frontend, backend and operator
  service); the correlation ID links the frontend/backend spans across the
  SOAP/JMS path.

## AB4 – Documentation complete

- **AB4.1** Each of the following positions exists, is current and is linked
  from [docs/index.md](index.md): goal, plan, concept, ADR + PDR,
  architecture including diagrams (infrastructure + services), process
  description, component description, data flow diagram, security
  architecture, threat model for all architecture components.
- **AB4.2** Each position names its project-specific sources and supplements:
  file paths, ADR/PDR references, task IDs and evidence links.
- **AB4.3** The threat model covers every component from
  [architecture.md](architecture.md) (see [threat-model.md](threat-model.md)).

## AB5 – No open points

- **AB5.1** There are no open findings, review items or conditions in reviews
  and in the backlog.
- **AB5.2** Delimitation as a table:

  | Counting | Cases |
  | --- | --- |
  | Counts as open | open finding (`F`) from a review; open condition (`A`) from a vote; unchecked acceptance criteria of a task; task in `Blocked` or with an open question; `TODO`/`FIXME` in production code without a linked task; failed check (red tests, lint errors) |
  | Does not count as open | non-blocking linter hint (warning/style) that is documented; consciously accepted exception with reason and reference; idea/nice-to-have without finding status |

- **AB5.3** A point is closed when it is fixed or explicitly documented as
  accepted (who, why, reference). Silent exceptions do not count.

## AB6 – Council assessment and release

- **AB6.1** Judge, Paladin, Skeptic and the governance agents (`documenter`,
  `chronicler`) assess AB4; the release is documented as a vote in the backlog
  task.

## AB7 – Human acceptance test

- **AB7.1** A human performs the acceptance scenario themself: load the
  operator values from `.operator-env`, start the stack with
  `./scripts/compose-up.sh up -d`, open `https://localhost:8443` with trust in
  `secrets/step-ca/certs/root_ca.crt`, sign in as `user1` on the Rauthy login
  page, calculate for example `7 + 2 = 9` and `7 / 2 = 3`, check the result
  and the own history, and sign out. Optionally check the `admin` view.
- **AB7.2** The human checks the trace specification in `otel-tui`: the
  calculation appears as one trace, the trace ID matches the `traceparent`
  meta tag of the initial HTML, and frontend and backend spans belong to the
  same trace.
- **AB7.3** The result (passed / findings) is documented, for example in the
  backlog task or under `docs/nachweise/<task-id>.md`.

## Project parameters

| Parameter | Value in this project |
| --- | --- |
| Number of operations | 4 |
| List of operations | `add`, `sub`, `mul`, `div` |
| Operand range | whole numbers (BigInteger), at most 100 digits, no zero operand; division truncates toward zero |
| Entry point | `https://localhost:8443` (nginx, TLS from step-ca) |
| Component chain | Browser → nginx → WebUI JavaScript → frontend → backend → operator service; H2 and Artemis for persistence and reply |
| External systems | `otel-tui` and `otel-mcp` on the host (OTLP export path through the OTel Collector) |
| Web UI | static WebUI in `services/webui/`, DE/EN toggle, input/result top and history bottom |
| Trace tag | `<meta name="traceparent" content="00-<trace-id>-<span-id>-01">` in the `<head>`, injected by nginx (`services/webui/nginx.conf`) |
| Health endpoints | `GET /actuator/health` (`{"status":"UP"}`) on the internal management ports of frontend, backend and operator services; compose health checks for IdP, step-ca, `db-init-gate` and `idp-bootstrap-gate`; H2, Artemis and OTel Collector have no own HTTP health endpoint |
| Infrastructure | nginx (`stub_status` port 8081), OTel Collector (internal metrics port 8888), H2, Artemis, Rauthy, step-ca |
| Human acceptance scenario | sign in on `https://localhost:8443` as `user1`, calculate `7 + 2` and `7 / 2`, check result and history, sign out |
| Specification checked in the tool | trace ID matches `traceparent` meta tag and appears as one trace in `otel-tui` |
| Tool | `otel-tui` (trace search), browser with the step-ca root as trust anchor |
| Project-specific supplements per document | sources, ADR/PDR references, task IDs and evidence links in each document |
