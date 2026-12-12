#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080}"

if ! command -v curl >/dev/null 2>&1; then
  echo "ERROR: curl is required" >&2
  exit 1
fi
if ! curl -sf "$BASE_URL/" >/dev/null; then
  echo "ERROR: WebUI not reachable at $BASE_URL" >&2
  exit 1
fi

fail=0
LAST_STATUS=""
LAST_RESULT=""
LAST_ERROR=""
LAST_HTTP=""
LAST_CODE=""

post_and_poll() {
  local a=$1 b=$2 op=$3
  local body code cid i status result err
  body=$(mktemp)
  code=$(curl -s -o "$body" -w '%{http_code}' -X POST "$BASE_URL/api/calculate" \
    --json "{\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}")
  if [ "$code" != "202" ]; then
    printf '  POST HTTP %s: %s\n' "$code" "$(cat "$body")"
    rm -f "$body"
    return 1
  fi
  cid=$(python3 -c 'import sys,json; print(json.load(sys.stdin)["correlationId"])' < "$body")
  rm -f "$body"
  printf '  correlationId=%s\n' "$cid"
  for i in $(seq 1 10); do
    sleep 0.5
    body=$(mktemp)
    code=$(curl -s -o "$body" -w '%{http_code}' "$BASE_URL/api/results/$cid")
    if [ "$code" = "202" ]; then
      rm -f "$body"
      continue
    fi
    if [ "$code" != "200" ]; then
      printf '  poll HTTP %s: %s\n' "$code" "$(cat "$body")"
      rm -f "$body"
      return 1
    fi
    status=$(python3 -c 'import sys,json; print(json.load(sys.stdin).get("status"))' < "$body")
    result=$(python3 -c 'import sys,json; d=json.load(sys.stdin); v=d.get("result"); print("" if v is None else v)' < "$body")
    err=$(python3 -c 'import sys,json; d=json.load(sys.stdin); v=d.get("errorCode"); print("" if v is None else v)' < "$body")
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
  code=$(curl -s -o "$body" -w '%{http_code}' -X POST "$BASE_URL/api/calculate" \
    --json "{\"a\":\"$a\",\"b\":\"$b\",\"operator\":\"$op\"}")
  errcode=$(python3 -c 'import sys,json; print(json.load(sys.stdin).get("code",""))' < "$body" 2>/dev/null || true)
  LAST_HTTP=$code
  LAST_CODE=$errcode
  printf '  POST HTTP %s code=%s\n' "$code" "$errcode"
  rm -f "$body"
}

check() {
  local label=$1
  if [ "$2" = "1" ]; then
    echo "  -> FAIL: $label"
    fail=1
  else
    echo "  -> PASS: $label"
  fi
}

echo "=== add: 2 + 3 ==="
echo 'Request: {"a":"2","b":"3","operator":"add"}'
if post_and_poll 2 3 add && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "5" ]; then
  check "add result 5" 0
else
  check "add result 5" 1
fi

echo "=== sub: 10 - 4 ==="
echo 'Request: {"a":"10","b":"4","operator":"sub"}'
if post_and_poll 10 4 sub && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "6" ]; then
  check "sub result 6" 0
else
  check "sub result 6" 1
fi

echo "=== mul: 6 * 7 ==="
echo 'Request: {"a":"6","b":"7","operator":"mul"}'
if post_and_poll 6 7 mul && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "42" ]; then
  check "mul result 42" 0
else
  check "mul result 42" 1
fi

echo "=== div: 20 / 4 ==="
echo 'Request: {"a":"20","b":"4","operator":"div"}'
if post_and_poll 20 4 div && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "5" ]; then
  check "div result 5" 0
else
  check "div result 5" 1
fi

echo "=== negative: -2 + 3 ==="
echo 'Request: {"a":"-2","b":"3","operator":"add"}'
if post_and_poll -2 3 add && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "1" ]; then
  check "negative result 1" 0
else
  check "negative result 1" 1
fi

echo "=== div truncation: -7 / 2 ==="
echo 'Request: {"a":"-7","b":"2","operator":"div"}'
if post_and_poll -7 2 div && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "-3" ]; then
  check "truncation result -3" 0
else
  check "truncation result -3" 1
fi

BIG=$(python3 -c "print('1'*40)")
echo "=== large 40-digit operand ==="
echo "Request: {\"a\":\"$BIG\",\"b\":\"1\",\"operator\":\"add\"}"
if post_and_poll "$BIG" 1 add && [ "$LAST_STATUS" = "done" ] && [ -n "$LAST_RESULT" ]; then
  check "large operand computed" 0
else
  check "large operand computed" 1
fi

echo "=== zero result: 5 - 5 ==="
echo 'Request: {"a":"5","b":"5","operator":"sub"}'
if post_and_poll 5 5 sub && [ "$LAST_STATUS" = "done" ] && [ "$LAST_RESULT" = "0" ]; then
  check "zero result 0" 0
else
  check "zero result 0" 1
fi

echo "=== error: zero operand ==="
echo 'Request: {"a":"0","b":"5","operator":"add"}'
post_error 0 5 add
if [ "$LAST_HTTP" = "400" ] && [ "$LAST_CODE" = "INVALID_OPERAND" ]; then
  check "zero operand 400 INVALID_OPERAND" 0
else
  check "zero operand 400 INVALID_OPERAND" 1
fi

echo "=== error: division by zero ==="
echo 'Request: {"a":"10","b":"0","operator":"div"}'
post_error 10 0 div
if [ "$LAST_HTTP" = "400" ] && [ "$LAST_CODE" = "INVALID_OPERAND" ]; then
  check "division by zero 400 INVALID_OPERAND" 0
else
  check "division by zero 400 INVALID_OPERAND" 1
fi

echo "=== error: non-numeric operand ==="
echo 'Request: {"a":"abc","b":"2","operator":"add"}'
post_error abc 2 add
if [ "$LAST_HTTP" = "400" ] && [ "$LAST_CODE" = "INVALID_OPERAND" ]; then
  check "non-numeric 400 INVALID_OPERAND" 0
else
  check "non-numeric 400 INVALID_OPERAND" 1
fi

BIG101=$(python3 -c "print('9'*101)")
echo "=== error: operand over 100-digit limit ==="
echo "Request: {\"a\":\"$BIG101\",\"b\":\"1\",\"operator\":\"add\"}"
post_error "$BIG101" 1 add
if [ "$LAST_HTTP" = "400" ] && [ "$LAST_CODE" = "OPERAND_TOO_LONG" ]; then
  check "over-limit 400 OPERAND_TOO_LONG" 0
else
  check "over-limit 400 OPERAND_TOO_LONG" 1
fi

echo "=== history ==="
history_json=$(curl -s "$BASE_URL/api/history")
echo "$history_json" | python3 -m json.tool 2>/dev/null || echo "$history_json"
count=$(printf '%s' "$history_json" | python3 -c 'import sys,json; print(len(json.load(sys.stdin)))')
echo "history count: $count"

if [ "$fail" -eq 0 ]; then
  echo "DEMO: all checks passed"
  exit 0
else
  echo "DEMO: failures present"
  exit 1
fi
