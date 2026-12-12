#!/usr/bin/env bash
# Observability proof: one calculation request produces one trace that spans
# the frontend and the backend, carries the correlation id as a span attribute
# and uses distinct span ids per service, as exported by the OTel collector.
#
# Runs on the host against a started compose stack. Exit 0 = pass, 1 = fail.
# CONTAINER_CMD overrides the container runtime (default: podman, else docker).
# --self-test checks the assertion logic against embedded fixtures, no stack.
# Assumes the collector's debug exporter prints the multiline span dump
# ("Resource attributes:", "Span #", "Trace ID :", "ID :").
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
POLL_TRIES="${POLL_TRIES:-10}"
POLL_SLEEP="${POLL_SLEEP:-0.5}"
COLLECTOR_TRIES="${COLLECTOR_TRIES:-10}"
COLLECTOR_SLEEP="${COLLECTOR_SLEEP:-1}"
CONTAINER_CMD="${CONTAINER_CMD:-}"

log() { printf '%s\n' "$*"; }
ok() { printf 'PASS: %s\n' "$*"; }
fail() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }

# --- Log parsing and assertions (shared by the live run and --self-test) -----
# One record per span: service|trace-id|span-id|attributes
parse_spans() {
  awk '
    function emit() {
      gsub(/[[:space:]]+/, " ", attrs)
      print cur_svc "|" tid "|" sid "|" attrs
      span = 0; tid = ""; sid = ""; attrs = ""
    }
    /ResourceSpans #[0-9]+/ { if (span) emit(); svc = ""; in_resource = 0 }
    /Resource attributes/ { in_resource = 1; next }
    in_resource && /service\.name/ {
      svc = $0
      sub(/.*service\.name[^:]*:[[:space:]]*/, "", svc)
      sub(/^Str\(/, "", svc)
      sub(/\).*/, "", svc)
      gsub(/[[:space:]]/, "", svc)
      in_resource = 0
      next
    }
    /^[[:space:]]*Span #[0-9]+/ {
      if (span) emit()
      span = 1
      cur_svc = svc
      next
    }
    span && /Trace ID[[:space:]]*:/ {
      tid = $0
      sub(/.*Trace ID[[:space:]]*:[[:space:]]*/, "", tid)
      gsub(/[[:space:]]/, "", tid)
      next
    }
    span && /^[[:space:]]*(Span[[:space:]]+)?ID[[:space:]]*:/ {
      sid = $0
      sub(/^[[:space:]]*(Span[[:space:]]+)?ID[[:space:]]*:[[:space:]]*/, "", sid)
      gsub(/[[:space:]]/, "", sid)
      next
    }
    span { attrs = attrs "\n" $0 }
    END { if (span) emit() }
  '
}

# verify_logs LOGS CORRELATION_ID: returns 0 when the correlation id appears as
# a span ATTRIBUTE (not a bare occurrence such as http.url) in exactly one
# trace, and that trace has a frontend span and a backend "calculate" span
# with distinct span ids. On failure VERIFY_REASON explains why.
verify_logs() {
  local logs="$1" cid="$2" trace_count=""
  SPANS="$(printf '%s\n' "$logs" | parse_spans)"
  CURRENT_TRACES="$(printf '%s\n' "$SPANS" \
    | awk -F'|' -v cid="$cid" \
        '$0 ~ ("correlation[._]?[Ii]d[[:space:]]*(:|=)[[:space:]]*(Str\\()?" cid) && $2 != "" { print $2 }' \
    | sort -u)"
  SHARED=""
  FRONT_LINE=""
  BACK_LINE=""
  FRONT_SPAN=""
  BACK_SPAN=""
  VERIFY_REASON=""

  if [ -z "$CURRENT_TRACES" ]; then
    if [ -z "$SPANS" ]; then
      VERIFY_REASON="no span blocks parsed from collector logs (expected the debug exporter multiline dump with 'Span #', 'Trace ID :', 'ID :')"
    else
      VERIFY_REASON="correlation id $cid not found as a span attribute in the collector logs"
    fi
    return 1
  fi

  trace_count="$(printf '%s\n' "$CURRENT_TRACES" | grep -c . || true)"
  if [ "$trace_count" -ne 1 ]; then
    VERIFY_REASON="correlation id $cid appears in spans of $trace_count traces, not one: $(printf '%s' "$CURRENT_TRACES" | tr '\n' ' ')"
    return 1
  fi

  SHARED="$CURRENT_TRACES"
  FRONT_LINE="$(grep -m1 -F -- "frontend|$SHARED|" <<< "$SPANS" || true)"
  BACK_LINES="$(grep -F -- "backend|$SHARED|" <<< "$SPANS" || true)"
  BACK_LINE="$(grep -m1 -E 'Name[[:space:]]*:[[:space:]]*calculate([[:space:]]|$)' <<< "$BACK_LINES" || true)"
  if [ -z "$FRONT_LINE" ]; then
    VERIFY_REASON="no frontend span for trace $SHARED carrying correlation id $cid"
    return 1
  fi
  if [ -z "$BACK_LINE" ]; then
    VERIFY_REASON="no backend calculate span for trace $SHARED carrying correlation id $cid"
    return 1
  fi

  FRONT_SPAN="$(printf '%s' "$FRONT_LINE" | cut -d'|' -f3)"
  BACK_SPAN="$(printf '%s' "$BACK_LINE" | cut -d'|' -f3)"
  if [ -z "$FRONT_SPAN" ]; then
    VERIFY_REASON="frontend span for trace $SHARED has no span id"
    return 1
  fi
  if [ -z "$BACK_SPAN" ]; then
    VERIFY_REASON="backend span for trace $SHARED has no span id"
    return 1
  fi
  if [ "$FRONT_SPAN" = "$BACK_SPAN" ]; then
    VERIFY_REASON="frontend and backend span ids are identical: $FRONT_SPAN"
    return 1
  fi
  return 0
}

# --- Self-test: assertion logic against embedded fixtures ---------------------
if [ "${1:-}" = "--self-test" ]; then
  FIXTURE_CID="6f1a3b2c-1111-2222-3333-444455556666"
  FIXTURE_GOOD="$(cat <<'EOF'
ResourceSpans #0
Resource attributes:
     -> service.name: Str(frontend)
Span #0
    Trace ID       : 4bf92f3577b34da6a3ce929d0e0e4736
    ID             : 00f067aa0ba902b7
    Name           : http post /api/calculate
Attributes:
     -> correlationId: Str(6f1a3b2c-1111-2222-3333-444455556666)
ResourceSpans #1
Resource attributes:
     -> service.name: Str(backend)
Span #0
    Trace ID       : 4bf92f3577b34da6a3ce929d0e0e4736
    Span ID        : a1b2c3d4e5f60789
    Name           : calculate
Attributes:
     -> correlation.id: Str(6f1a3b2c-1111-2222-3333-444455556666)
EOF
)"
  FIXTURE_BAD="$(cat <<'EOF'
ResourceSpans #0
Resource attributes:
     -> service.name: Str(frontend)
Span #0
    Trace ID       : 4bf92f3577b34da6a3ce929d0e0e4736
    ID             : 00f067aa0ba902b7
    Name           : http post /api/calculate
Attributes:
     -> correlationId: Str(6f1a3b2c-1111-2222-3333-444455556666)
ResourceSpans #1
Resource attributes:
     -> service.name: Str(backend)
Span #0
    Trace ID       : aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa
    Span ID        : a1b2c3d4e5f60789
    Name           : calculate
Attributes:
     -> correlation.id: Str(6f1a3b2c-1111-2222-3333-444455556666)
EOF
)"
  SELF_TEST_FAILED=0
  if verify_logs "$FIXTURE_GOOD" "$FIXTURE_CID"; then
    ok "self-test: shared trace with correlation attribute accepted"
  else
    printf 'FAIL: self-test: good fixture rejected: %s\n' "$VERIFY_REASON" >&2
    SELF_TEST_FAILED=1
  fi
  if verify_logs "$FIXTURE_BAD" "$FIXTURE_CID"; then
    printf 'FAIL: self-test: negative fixture unexpectedly accepted\n' >&2
    SELF_TEST_FAILED=1
  else
    ok "self-test: negative fixture rejected: $VERIFY_REASON"
  fi
  exit "$SELF_TEST_FAILED"
fi

# --- Container runtime -------------------------------------------------------
if [ -z "$CONTAINER_CMD" ]; then
  if command -v podman >/dev/null 2>&1; then
    CONTAINER_CMD=podman
  elif command -v docker >/dev/null 2>&1; then
    CONTAINER_CMD=docker
  fi
fi
[ -n "$CONTAINER_CMD" ] || fail "neither podman nor docker found (set CONTAINER_CMD to override)"
command -v "$CONTAINER_CMD" >/dev/null 2>&1 || fail "container command not found: $CONTAINER_CMD"

for tool in curl awk grep sed sort cut tr seq; do
  command -v "$tool" >/dev/null 2>&1 || fail "required tool not found: $tool"
done

# --- 1. Trigger a calculation -------------------------------------------------
RESPONSE="$(curl -sS --json '{"a":"6","b":"7","operator":"mul"}' "$BASE_URL/api/calculate")" \
  || fail "POST $BASE_URL/api/calculate failed"

if command -v python3 >/dev/null 2>&1; then
  CORRELATION_ID="$(printf '%s' "$RESPONSE" \
    | python3 -c 'import json,sys; print(json.load(sys.stdin).get("correlationId") or "")' 2>/dev/null || true)"
else
  CORRELATION_ID="$(printf '%s' "$RESPONSE" \
    | sed -n 's/.*"correlationId"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
fi
[ -n "${CORRELATION_ID:-}" ] || fail "no correlationId in response: $RESPONSE"
log "correlation id: $CORRELATION_ID"

# --- 2. Wait for the result ---------------------------------------------------
STATUS=""
BODY=""
for _ in $(seq 1 "$POLL_TRIES"); do
  BODY="$(curl -sS "$BASE_URL/api/results/$CORRELATION_ID" || true)"
  STATUS="$(printf '%s' "$BODY" | sed -n 's/.*"status"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')"
  [ "$STATUS" = "done" ] && break
  sleep "$POLL_SLEEP"
done
[ "$STATUS" = "done" ] \
  || fail "result $CORRELATION_ID not done after $POLL_TRIES tries (status: ${STATUS:-none}, body: ${BODY:-none})"
ok "calculation finished"

# --- 3. Locate the collector and read its logs --------------------------------
# Prefer the compose service label; podman-compose sets docker-compose labels.
# Fall back to a name match, always excluding host tools such as the otel TUI.
CANDIDATES="$("$CONTAINER_CMD" ps --filter 'label=com.docker.compose.service=otel-collector' \
  --format '{{.Names}}' 2>/dev/null | grep -iv tui | sort -u || true)"
if [ -z "$CANDIDATES" ]; then
  CANDIDATES="$("$CONTAINER_CMD" ps --format '{{.Names}}' 2>/dev/null | grep -i otel | grep -iv tui | sort -u || true)"
fi
CANDIDATE_COUNT="$(printf '%s\n' "$CANDIDATES" | grep -c . || true)"
[ "$CANDIDATE_COUNT" -ne 0 ] || fail "no otel collector container found via $CONTAINER_CMD ps"
[ "$CANDIDATE_COUNT" -eq 1 ] \
  || fail "ambiguous otel collector: expected exactly 1 container, found $CANDIDATE_COUNT: $(printf '%s' "$CANDIDATES" | tr '\n' ' ')"
COLLECTOR="$CANDIDATES"
log "collector container: $COLLECTOR"

FOUND=0
VERIFY_REASON=""
for _ in $(seq 1 "$COLLECTOR_TRIES"); do
  LOGS="$("$CONTAINER_CMD" logs --tail 2000 "$COLLECTOR" 2>&1 || true)"
  if verify_logs "$LOGS" "$CORRELATION_ID"; then
    FOUND=1
    break
  fi
  sleep "$COLLECTOR_SLEEP"
done
[ "$FOUND" -eq 1 ] \
  || fail "${VERIFY_REASON:-collector logs unavailable} (after $COLLECTOR_TRIES collector polls)"

ok "trace $SHARED continued across frontend -> backend"
printf 'trace id: %s\n' "$SHARED"
printf 'services: frontend (span %s), backend (span %s)\n' "$FRONT_SPAN" "$BACK_SPAN"
printf 'correlation id attribute: %s\n' "$CORRELATION_ID"
