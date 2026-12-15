#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
BASE_URL="${BASE_URL:-https://localhost:8443}"
CA_CERT="${CA_CERT:-$ROOT_DIR/secrets/step-ca/certs/root_ca.crt}"
API_PATH="/api/history"

if ! command -v curl >/dev/null 2>&1; then
  echo "ERROR: curl is required" >&2
  exit 1
fi
if [ ! -r "$CA_CERT" ]; then
  echo "ERROR: CA certificate not readable at $CA_CERT" >&2
  echo "Run scripts/step-ca-init.sh and start the stack first." >&2
  exit 1
fi

# The entry point is HTTPS with the step-ca trust anchor; never disable
# certificate verification (invariant I8).
curl_ca() {
  curl --cacert "$CA_CERT" "$@"
}
json_supported=0
if curl --help all 2>/dev/null | grep -q -- '--json'; then
  json_supported=1
elif curl --help 2>/dev/null | grep -q -- '--json'; then
  json_supported=1
fi
if [ "$json_supported" -ne 1 ]; then
  echo "ERROR: curl must support --json" >&2
  exit 1
fi
if ! command -v python3 >/dev/null 2>&1; then
  echo "ERROR: python3 is required" >&2
  exit 1
fi

if ! curl_ca -sf "$BASE_URL/" >/dev/null 2>&1; then
  echo "ERROR: WebUI not reachable at $BASE_URL" >&2
  exit 1
fi

mkdir -p /tmp/opencode

fail=0
LAST_STATUS=""
LAST_RESULT=""
LAST_ERROR=""
LAST_HTTP=""
LAST_CODE=""
RUN_RESULTS=""
SUCCESSFUL=0

post_and_poll() {
  local a=$1 b=$2 op=$3
  local body code cid i status result err
  body=$(mktemp)
  code=$(curl_ca -s -o "$body" -w '%{http_code}' -X POST "$BASE_URL/api/calculate" \
    --json "{\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}" 2>/dev/null) || code="000"
  if [ "$code" != "202" ]; then
    printf '  POST HTTP %s: %s\n' "$code" "$(cat "$body" 2>/dev/null)"
    rm -f "$body"
    return 1
  fi
  cid=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["correlationId"])' < "$body" 2>/dev/null) || cid=""
  if [ -z "$cid" ]; then
    echo "  ERROR: malformed POST response (no correlationId)"
    rm -f "$body"
    return 1
  fi
  rm -f "$body"
  printf '  correlationId=%s\n' "$cid"
  for i in $(seq 1 10); do
    sleep 0.5
    body=$(mktemp)
    code=$(curl_ca -s -o "$body" -w '%{http_code}' "$BASE_URL/api/results/$cid" 2>/dev/null) || code="000"
    if [ "$code" = "202" ]; then
      rm -f "$body"
      continue
    fi
    if [ "$code" != "200" ]; then
      printf '  poll HTTP %s: %s\n' "$code" "$(cat "$body" 2>/dev/null)"
      rm -f "$body"
      return 1
    fi
    status=$(python3 -c 'import sys,json; print(json.load(sys.stdin).get("status"))' < "$body" 2>/dev/null) || status=""
    result=$(python3 -c 'import sys,json; d=json.load(sys.stdin); v=d.get("result"); print("" if v is None else v)' < "$body" 2>/dev/null) || result=""
    err=$(python3 -c 'import sys,json; d=json.load(sys.stdin); v=d.get("errorCode"); print("" if v is None else v)' < "$body" 2>/dev/null) || err=""
    if [ -z "$status" ]; then
      echo "  ERROR: malformed poll response"
      rm -f "$body"
      return 1
    fi
    rm -f "$body"
    LAST_STATUS=$status
    LAST_RESULT=$result
    LAST_ERROR=$err
    printf '  polled: status=%s result=%s errorCode=%s\n' "$status" "$result" "$err"
    return 0
  done
  echo "  ERROR: polling timed out"
  return 1
}

post_error() {
  local a=$1 b=$2 op=$3
  local body code errcode
  body=$(mktemp)
  code=$(curl_ca -s -o "$body" -w '%{http_code}' -X POST "$BASE_URL/api/calculate" \
    --json "{\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}" 2>/dev/null) || code="000"
  errcode=$(python3 -c 'import sys,json; print(json.load(sys.stdin).get("code",""))' < "$body" 2>/dev/null) || errcode=""
  if [ -z "$errcode" ] && [ "$code" != "202" ]; then
    errcode="(unparsed)"
  fi
  LAST_HTTP=$code
  LAST_CODE=$errcode
  printf '  POST HTTP %s code=%s\n' "$code" "$errcode"
  rm -f "$body"
}

check() {
  local label=$1 rc=$2
  if [ "$rc" -eq 0 ]; then
    echo "  -> PASS: $label"
  else
    echo "  -> FAIL: $label"
    fail=1
  fi
}

run_valid() {
  local label=$1 a=$2 b=$3 op=$4 expected=$5
  echo "=== $label ==="
  echo "Request: {\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}"
  if post_and_poll "$a" "$b" "$op" && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "$expected" ]; then
    RUN_RESULTS="$RUN_RESULTS $LAST_RESULT"
    SUCCESSFUL=$((SUCCESSFUL + 1))
    check "$label result $expected" 0
  else
    check "$label result $expected" 1
  fi
}

echo "=== add: 2 + 3 ==="
run_valid "add" 2 3 add 5
echo "=== sub: 10 - 4 ==="
run_valid "sub" 10 4 sub 6
echo "=== mul: 6 * 7 ==="
run_valid "mul" 6 7 mul 42
echo "=== div: 20 / 4 ==="
run_valid "div" 20 4 div 5
echo "=== negative: -2 + 3 ==="
run_valid "negative" -2 3 add 1
echo "=== div truncation: -7 / 2 ==="
run_valid "truncation" -7 2 div -3
BIG=$(python3 -c "print('1'*40)")
echo "=== large 40-digit operand ==="
echo "Request: {\"a\":\"$BIG\",\"b\":\"1\",\"operator\":\"add\"}"
if post_and_poll "$BIG" 1 add && [ "$LAST_STATUS" = "done" ] && [ -n "$LAST_RESULT" ]; then
  RUN_RESULTS="$RUN_RESULTS $LAST_RESULT"
  SUCCESSFUL=$((SUCCESSFUL + 1))
  check "large operand computed" 0
else
  check "large operand computed" 1
fi
echo "=== zero result: 5 - 5 ==="
run_valid "zero result" 5 5 sub 0

run_error() {
  local label=$1 a=$2 b=$3 op=$4 code=$5
  echo "=== error: $label ==="
  echo "Request: {\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}"
  post_error "$a" "$b" "$op"
  if [ "$LAST_HTTP" = "400" ] && [ "$LAST_CODE" = "$code" ]; then
    check "$label 400 $code" 0
  else
    check "$label 400 $code" 1
  fi
}

run_error "zero operand" 0 5 add INVALID_OPERAND
run_error "division by zero" 10 0 div INVALID_OPERAND
run_error "non-numeric operand" abc 2 add INVALID_OPERAND
BIG101=$(python3 -c "print('9'*101)")
run_error "operand over 100-digit limit" "$BIG101" 1 add OPERAND_TOO_LONG

echo "=== stored calculations ==="
HJSON=$(curl_ca -s "$BASE_URL$API_PATH" 2>/dev/null) || HJSON=""
if [ -z "$HJSON" ]; then
  echo "  ERROR: empty response"
  check "list assertion" 1
else
  set +e
  out=$(printf '%s' "$HJSON" | python3 -c '
import sys, json
expected = [x for x in sys.argv[1].split() if x]
succ = int(sys.argv[2])
data = json.load(sys.stdin)
count = len(data)
results = [str(e.get("result")) for e in data]
present = all(r in results for r in expected)
ok = count <= 10 and present and succ > 0 and count >= min(succ, 10)
print(f"list count: {count}; expected present: {present}; success this run: {succ}")
sys.exit(0 if ok else 1)
' "$RUN_RESULTS" "$SUCCESSFUL" 2>/tmp/opencode/demo-list.err)
  rc=$?
  set -e
  printf '%s\n' "$out" | tee /tmp/opencode/demo-list.out
  if [ "$rc" -ne 0 ]; then
    cat /tmp/opencode/demo-list.err >&2
    check "list assertion" 1
  else
    check "list assertion (count<=10, all run results present)" 0
  fi
fi

if [ "$fail" -eq 0 ]; then
  echo "DEMO: all checks passed"
  exit 0
else
  echo "DEMO: failures present"
  exit 1
fi
EOF