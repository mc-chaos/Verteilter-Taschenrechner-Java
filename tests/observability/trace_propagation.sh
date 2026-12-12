#!/usr/bin/env bash
# Observability proof: one calculation request produces one trace that spans
# the frontend and the backend, carries the correlation id as a span attribute
# and uses distinct span ids per service, as exported by the OTel collector.
#
# Runs on the host against a started compose stack. Exit 0 = pass, 1 = fail.
# Assumes the collector's debug exporter prints the multiline span dump
# ("Resource attributes:", "Span #", "Trace ID :", "ID :").
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"
POLL_TRIES="${POLL_TRIES:-10}"
POLL_SLEEP="${POLL_SLEEP:-0.5}"
COLLECTOR_TRIES="${COLLECTOR_TRIES:-10}"
COLLECTOR_SLEEP="${COLLECTOR_SLEEP:-1}"

log() { printf '%s\n' "$*"; }
ok() { printf 'PASS: %s\n' "$*"; }
fail() { printf 'FAIL: %s\n' "$*" >&2; exit 1; }

for tool in curl podman awk grep sed sort cut tr seq; do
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
CANDIDATES="$(podman ps --filter 'label=com.docker.compose.service=otel-collector' \
  --format '{{.Names}}' 2>/dev/null | grep -iv tui | sort -u || true)"
if [ -z "$CANDIDATES" ]; then
  CANDIDATES="$(podman ps --format '{{.Names}}' 2>/dev/null | grep -i otel | grep -iv tui | sort -u || true)"
fi
CANDIDATE_COUNT="$(printf '%s\n' "$CANDIDATES" | grep -c . || true)"
[ "$CANDIDATE_COUNT" -ne 0 ] || fail "no otel collector container found via podman ps"
[ "$CANDIDATE_COUNT" -eq 1 ] \
  || fail "ambiguous otel collector: expected exactly 1 container, found $CANDIDATE_COUNT: $(printf '%s' "$CANDIDATES" | tr '\n' ' ')"
COLLECTOR="$CANDIDATES"
log "collector container: $COLLECTOR"

FOUND=0
SHARED=""
CURRENT_TRACES=""
SPANS=""
FRONT_LINE=""
BACK_LINE=""

for _ in $(seq 1 "$COLLECTOR_TRIES"); do
  LOGS="$(podman logs --tail 2000 "$COLLECTOR" 2>&1 || true)"
  # One record per span: service|trace-id|span-id|attributes
  SPANS="$(printf '%s\n' "$LOGS" | awk '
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
  ')"

  # Tie the trace to THIS request: only a span ATTRIBUTE with the correlation
  # id counts. A bare occurrence (for example inside http.url of the
  # GET /api/results/{id} trace) must not select a trace.
  CURRENT_TRACES="$(printf '%s\n' "$SPANS" \
    | awk -F'|' -v cid="$CORRELATION_ID" \
        '$0 ~ ("correlation[._]?[Ii]d[[:space:]]*(:|=)[[:space:]]*(Str\\()?" cid) && $2 != "" { print $2 }' \
    | sort -u)"

  SHARED=""
  FRONT_LINE=""
  BACK_LINE=""
  if [ "$(printf '%s\n' "$CURRENT_TRACES" | grep -c . || true)" -eq 1 ]; then
    SHARED="$CURRENT_TRACES"
    FRONT_LINE="$(grep -m1 -F -- "frontend|$SHARED|" <<< "$SPANS" || true)"
    BACK_LINES="$(grep -F -- "backend|$SHARED|" <<< "$SPANS" || true)"
    BACK_LINE="$(grep -m1 -E 'Name[[:space:]]*:[[:space:]]*calculate([[:space:]]|$)' <<< "$BACK_LINES" || true)"
    if [ -n "$FRONT_LINE" ] && [ -n "$BACK_LINE" ]; then
      FOUND=1
      break
    fi
  fi
  sleep "$COLLECTOR_SLEEP"
done

if [ -z "$CURRENT_TRACES" ]; then
  if [ -z "$SPANS" ]; then
    fail "no span blocks parsed from collector logs (expected the debug exporter multiline dump with 'Span #', 'Trace ID :', 'ID :')"
  fi
  fail "correlation id $CORRELATION_ID not found as a span attribute in the collector logs"
fi
TRACE_COUNT="$(printf '%s\n' "$CURRENT_TRACES" | grep -c . || true)"
[ "$TRACE_COUNT" -eq 1 ] \
  || fail "correlation id $CORRELATION_ID appears in spans of $TRACE_COUNT traces, not one: $(printf '%s' "$CURRENT_TRACES" | tr '\n' ' ')"
SHARED="$CURRENT_TRACES"
[ -n "$FRONT_LINE" ] || fail "no frontend span for trace $SHARED carrying correlation id $CORRELATION_ID"
[ -n "$BACK_LINE" ] || fail "no backend calculate span for trace $SHARED carrying correlation id $CORRELATION_ID"
[ "$FOUND" -eq 1 ] || fail "trace $SHARED carrying correlation id $CORRELATION_ID did not stabilise in the collector logs"

FRONT_SPAN="$(printf '%s' "$FRONT_LINE" | cut -d'|' -f3)"
BACK_SPAN="$(printf '%s' "$BACK_LINE" | cut -d'|' -f3)"
[ -n "$FRONT_SPAN" ] || fail "frontend span for trace $SHARED has no span id"
[ -n "$BACK_SPAN" ] || fail "backend span for trace $SHARED has no span id"
[ "$FRONT_SPAN" != "$BACK_SPAN" ] \
  || fail "frontend and backend span ids are identical: $FRONT_SPAN"

ok "trace $SHARED continued across frontend -> backend"
printf 'trace id: %s\n' "$SHARED"
printf 'services: frontend (span %s), backend (span %s)\n' "$FRONT_SPAN" "$BACK_SPAN"
printf 'correlation id attribute: %s\n' "$CORRELATION_ID"
