# Observability proof

`trace_propagation.sh` proves that one calculation request yields one trace
spanning frontend and backend, with the correlation id as a span attribute
and distinct span ids per service.

Run `bash tests/observability/trace_propagation.sh` against a started stack
(`http://localhost:8080`, override with `BASE_URL`). The container runtime is
`podman` if available, else `docker`; override with `CONTAINER_CMD`.
`bash tests/observability/trace_propagation.sh --self-test` checks the
assertion logic against embedded fixtures without a stack.

Prerequisites: the collector's logs are readable, and its debug exporter runs
with detailed verbosity (`DEBUG_VERBOSITY=detailed`, demo-only) so the
multiline span dump (`Resource attributes:`, `Span #`, `Trace ID :`, `ID :`)
contains the service names, span ids and attributes.

## WebUI trace boundary

`trace_webui_boundary.mjs` asserts the WebUI part of TASK-40.4 from the OTLP
export: one trace per calculation round, the HTML trace ID reused on the
calculate, result and last-ten requests, and a rotated trace ID for a new
calculation. It boots the real `services/webui/otel.js` and `app.js` in a vm
with a DOM and fetch double:

```bash
node --test tests/observability/trace_webui_boundary.mjs
```

The suite is red on the current base: the WebUI sends no `traceparent` on its
API requests and does not rotate the trace ID per calculation. The full-chain
assertion (nginx, frontend, backend/operator, DB, MQ, reply, WebUI) needs the
Java OTLP export of TASK-40.3; it is not guessed here and stays open until
that export is observable.
