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
