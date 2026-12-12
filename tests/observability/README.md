# Observability proof

`trace_propagation.sh` proves that one calculation request yields one trace
spanning frontend and backend, with the correlation id as a span attribute
and distinct span ids per service.

Run `bash tests/observability/trace_propagation.sh` against a started stack
(`http://localhost:8080`, override with `BASE_URL`). Prerequisite: the
collector's logs are readable via `podman logs`, and its debug exporter
prints the multiline span dump (`Resource attributes:`, `Span #`,
`Trace ID :`, `ID :`).
