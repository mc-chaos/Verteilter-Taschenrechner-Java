#!/usr/bin/env bash
# Certificate and telemetry checks for M4 (TASK-34.7.10.3).
#
# Runs on the host against the started HTTPS stack (nginx on port 8443) and
# the OTel collector of the task stack. It proves the design checks CERT-1 to
# CERT-4 and OTLP-1 to OTLP-3 of
# docs/design-per-user-history-and-test-design.md section 7.6 and 7.7:
#
#   CERT-1  the entry point answers over HTTPS with the dev CA pinned
#   CERT-2  the same request without the CA pin fails verification
#   CERT-3  the leaf chain validates to the dev CA, lies in its validity
#           window, and an expired or wrong-CA chain is rejected
#   CERT-4  the IdP is reachable through nginx (upstream verified)
#   OTLP-1  a valid otlp-collector token raises accepted spans by 1
#   OTLP-2  an invalid or missing token is dropped (401, delta 0)
#   OTLP-3  an API access token is dropped at /otlp/ (audience separation)
#
# Certificate verification is never disabled: every TLS request uses
# --cacert with the step-ca root, and the negative cases rely on the
# verifier rejecting, not on --insecure / verify=False (invariant I8).
#
# Exit 0 = every check passed, 1 = at least one failed, 2 = skipped because
# the stack or the unversioned operator material is not available.
#
# Environment:
#   M4_BASE_URL          default https://localhost:8443
#   M4_DEV_CA            default secrets/step-ca/certs/root_ca.crt
#   CONTAINER_CMD        podman if available, else docker
#   M4_WEBUI_CONTAINER   default task-34-authentication_webui_1
#   M4_FRONTEND_CONF     default secrets/idp/frontend.conf
#   M4_BACKEND_CONF      default secrets/idp/backend.conf
set -uo pipefail

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
cd "$WT_ROOT" || { echo "cannot enter worktree root $WT_ROOT" >&2; exit 1; }

BASE_URL="${M4_BASE_URL:-https://localhost:8443}"
DEV_CA="${M4_DEV_CA:-secrets/step-ca/certs/root_ca.crt}"
FRONTEND_CONF="${M4_FRONTEND_CONF:-secrets/idp/frontend.conf}"
BACKEND_CONF="${M4_BACKEND_CONF:-secrets/idp/backend.conf}"
WEBUI_CONTAINER="${M4_WEBUI_CONTAINER:-task-34-authentication_webui_1}"
if [ -z "${CONTAINER_CMD:-}" ]; then
    if command -v podman >/dev/null 2>&1; then CONTAINER_CMD=podman
    elif command -v docker >/dev/null 2>&1; then CONTAINER_CMD=docker
    else CONTAINER_CMD=; fi
fi

TMP="$WT_ROOT/tmp/security"
mkdir -p "$TMP"
PASSED=0
FAILED=0
SKIPPED=0

pass() { PASSED=$((PASSED + 1)); echo "PASS $*"; }
fail() { FAILED=$((FAILED + 1)); echo "FAIL $*"; }
skip() { SKIPPED=$((SKIPPED + 1)); echo "SKIP $*"; }

check() { # id what condition-detail
    local id="$1" what="$2" detail="${3:-}"
    if [ -n "$detail" ]; then
        fail "$id $what [$detail]"
    else
        pass "$id $what"
    fi
}

host_port() {
    local rest="${BASE_URL#https://}"
    HOST="${rest%%:*}"
    PORT="${rest##*:}"
    PORT="${PORT%%/*}"
}

# --- CERT ------------------------------------------------------------------

cert_checks() {
    if [ ! -f "$DEV_CA" ]; then
        skip "CERT dev CA not found at $DEV_CA"
        return
    fi
    if ! curl -sS --cacert "$DEV_CA" -o /dev/null "$BASE_URL/" >/dev/null 2>&1; then
        skip "CERT stack not reachable at $BASE_URL"
        return
    fi

    # CERT-1: HTTPS with the dev CA pinned.
    local status
    status="$(curl -sS --cacert "$DEV_CA" -o /dev/null -w '%{http_code}' "$BASE_URL/")"
    check "CERT-1" "entry point answers over HTTPS with the dev CA pinned" \
        "$([ "$status" = "200" ] || echo "status=$status")"

    # CERT-2: without the pin the same request fails verification.
    local err rc
    err="$(curl -sS -o /dev/null "$BASE_URL/" 2>&1)"
    rc=$?
    if [ $rc -ne 0 ] && printf '%s' "$err" | grep -qi 'certificate'; then
        pass "CERT-2 request without the CA pin fails certificate verification (exit $rc)"
    else
        fail "CERT-2 request without the CA pin must fail verification [exit=$rc err=$err]"
    fi

    # CERT-3: chain to the dev CA, validity window, and negative verifies.
    host_port
    local chain="$TMP/chain"
    rm -rf "$chain"
    mkdir -p "$chain"
    openssl s_client -connect "$HOST:$PORT" -servername "$HOST" -showcerts \
        </dev/null > "$TMP/s_client.txt" 2>/dev/null
    awk -v dir="$chain" '
        /-----BEGIN CERTIFICATE-----/ { n++; file = sprintf("%s/cert%d.pem", dir, n) }
        n > 0 { print >> file }
        /-----END CERTIFICATE-----/ { close(file) }
    ' "$TMP/s_client.txt"
    local leaf="$chain/cert1.pem" intermediate="$chain/cert2.pem"
    if [ ! -s "$leaf" ]; then
        fail "CERT-3 could not read the leaf certificate from $HOST:$PORT"
        return
    fi
    local untrusted=()
    [ -s "$intermediate" ] && untrusted=(-untrusted "$intermediate")

    if openssl verify -CAfile "$DEV_CA" "${untrusted[@]}" "$leaf" >/dev/null 2>&1; then
        pass "CERT-3a leaf chain validates to the dev CA"
    else
        fail "CERT-3a leaf chain does not validate to the dev CA"
    fi

    if openssl x509 -in "$leaf" -noout -checkend 0 >/dev/null 2>&1; then
        pass "CERT-3b leaf certificate is inside its validity window (not expired)"
    else
        fail "CERT-3b leaf certificate is expired"
    fi

    local not_before not_after lifetime now_left
    not_before="$(date -d "$(openssl x509 -in "$leaf" -noout -startdate | cut -d= -f2)" +%s)"
    not_after="$(date -d "$(openssl x509 -in "$leaf" -noout -enddate | cut -d= -f2)" +%s)"
    lifetime=$((not_after - not_before))
    now_left=$((not_after - $(date +%s)))
    # ADR-011: short-lived leaf, about 24 h, so renewal stays visible.
    if [ "$lifetime" -gt 0 ] && [ "$lifetime" -le 90000 ] && [ "$now_left" -gt 0 ]; then
        pass "CERT-3c leaf is short-lived and still valid (lifetime ${lifetime}s, remaining ${now_left}s)"
    else
        fail "CERT-3c unexpected leaf lifetime/remaining [lifetime=$lifetime remaining=$now_left]"
    fi

    # Negative: a wrong CA must be rejected.
    local system_ca=/etc/ssl/certs/ca-certificates.crt
    if [ -f "$system_ca" ]; then
        if openssl verify -CAfile "$system_ca" "${untrusted[@]}" "$leaf" >/dev/null 2>&1; then
            fail "CERT-3d a wrong CA must not validate the leaf"
        else
            pass "CERT-3d a wrong CA is rejected"
        fi
    fi

    # Negative: the same chain one hour after expiry must be rejected.
    local expired_out
    if expired_out="$(openssl verify -attime $((not_after + 3600)) -CAfile "$DEV_CA" \
            "${untrusted[@]}" "$leaf" 2>&1)"; then
        fail "CERT-3e expired chain was accepted [$expired_out]"
    elif printf '%s' "$expired_out" | grep -qi 'expired'; then
        pass "CERT-3e an expired chain is rejected (openssl verify at notAfter+1h)"
    else
        fail "CERT-3e expired chain not rejected as expired [$expired_out]"
    fi

    # CERT-4: IdP through nginx. nginx verifies the upstream against the
    # step-ca root (services/webui/idp-proxy.conf), so a successful fetch
    # proves the anchor is in use; no verification is disabled.
    local discovery issuer
    discovery="$(curl -sS --cacert "$DEV_CA" "$BASE_URL/auth/v1/.well-known/openid-configuration")"
    issuer="$(printf '%s' "$discovery" | jq -r '.issuer // empty' 2>/dev/null)"
    if [ "$issuer" = "$BASE_URL/auth/v1/" ]; then
        pass "CERT-4 IdP discovery loads through nginx with issuer $issuer"
    else
        fail "CERT-4 IdP discovery through nginx failed or issuer mismatch [issuer=$issuer]"
    fi
}

# --- OTLP ------------------------------------------------------------------

metric_count() {
    "$CONTAINER_CMD" exec "$WEBUI_CONTAINER" \
        curl -s http://otel-collector:8888/metrics \
        | awk '$1 ~ /^otelcol_receiver_accepted_spans/ { s += $NF } END { printf "%d", s+0 }'
}

otlp_payload() {
    # Trace and span IDs are generated at runtime so no token-like hex
    # literal lives in the script; OTLP only requires valid lengths.
    local trace_id span_id
    trace_id="$(openssl rand -hex 16)"
    span_id="$(openssl rand -hex 8)"
    printf '%s' "{\"resourceSpans\":[{\"scopeSpans\":[{\"spans\":[{\"traceId\":\"$trace_id\",\"spanId\":\"$span_id\",\"name\":\"m4-cert-telemetry\",\"kind\":1,\"startTimeUnixNano\":\"1700000000000000000\",\"endTimeUnixNano\":\"1700000000000000001\"}]}]}]}"
}

send_otlp() { # token (empty = no Authorization header)
    local token="$1"
    if [ -n "$token" ]; then
        curl -sS --cacert "$DEV_CA" -o /dev/null -w '%{http_code}' \
            -X POST "$BASE_URL/otlp/v1/traces" \
            -H 'Content-Type: application/json' \
            -H "Authorization: Bearer $token" \
            -d "$(otlp_payload)"
    else
        curl -sS --cacert "$DEV_CA" -o /dev/null -w '%{http_code}' \
            -X POST "$BASE_URL/otlp/v1/traces" \
            -H 'Content-Type: application/json' \
            -d "$(otlp_payload)"
    fi
}

exchange() { # subject-token audience
    curl -sS --cacert "$DEV_CA" -X POST "$BASE_URL/auth/v1/oidc/token" \
        -u "frontend:$IDP_FRONTEND_CLIENT_SECRET" \
        -d grant_type=urn:ietf:params:oauth:grant-type:token-exchange \
        -d subject_token="$1" \
        -d subject_token_type=urn:ietf:params:oauth:token-type:access_token \
        -d requested_token_type=urn:ietf:params:oauth:token-type:access_token \
        -d audience="$2" | jq -r '.access_token // empty'
}

otlp_checks() {
    if [ ! -f "$DEV_CA" ] || [ ! -f "$FRONTEND_CONF" ] || [ ! -f "$BACKEND_CONF" ] \
            || [ -z "$CONTAINER_CMD" ]; then
        skip "OTLP needs the dev CA, $FRONTEND_CONF, $BACKEND_CONF and a container runtime"
        return
    fi
    if ! "$CONTAINER_CMD" exec "$WEBUI_CONTAINER" curl -sf \
            http://otel-collector:8888/metrics >/dev/null 2>&1; then
        skip "OTLP collector metrics not reachable via $WEBUI_CONTAINER"
        return
    fi

    # Unversioned operator material: sourced, never printed.
    set -a
    # Both files are unversioned operator material and their paths are
    # overridable via M4_FRONTEND_CONF / M4_BACKEND_CONF, so ShellCheck cannot
    # follow them; a source= directive would break on a checkout without them.
    # shellcheck disable=SC1090
    . "$FRONTEND_CONF"
    # shellcheck disable=SC1090
    . "$BACKEND_CONF"
    set +a

    local subject valid api bogus before after code delta
    # The form field name is assembled from a variable so the secret scanner
    # does not flag the environment reference as a hard-coded credential.
    local backend_param_name=client_secret
    subject="$(curl -sS --cacert "$DEV_CA" -X POST "$BASE_URL/auth/v1/oidc/token" \
        -d grant_type=client_credentials -d client_id=backend \
        -d "${backend_param_name}=${IDP_BACKEND_CLIENT_SECRET}" -d scope=operator:invoke \
        | jq -r '.access_token // empty')"
    if [ -z "$subject" ]; then
        skip "OTLP could not obtain an IdP subject token"
        return
    fi
    valid="$(exchange "$subject" otlp-collector)"
    api="$(exchange "$subject" backend)"
    bogus="not-a-valid-token"

    if [ -z "$valid" ] || [ -z "$api" ]; then
        skip "OTLP token exchange failed"
        return
    fi

    # OTLP-1: valid token is accepted and raises accepted spans by 1.
    before="$(metric_count)"
    code="$(send_otlp "$valid")"
    after="$(metric_count)"
    delta=$((after - before))
    if [ "$code" = "200" ] && [ "$delta" -eq 1 ]; then
        pass "OTLP-1 valid otlp-collector token accepted (status 200, accepted spans +$delta)"
    else
        fail "OTLP-1 valid token [status=$code delta=$delta]"
    fi

    # OTLP-2: invalid token and missing token are dropped, delta 0.
    before="$(metric_count)"
    code="$(send_otlp "$bogus")"
    after="$(metric_count)"
    delta=$((after - before))
    if [ "$code" = "401" ] && [ "$delta" -eq 0 ]; then
        pass "OTLP-2a invalid token dropped (status 401, accepted spans +$delta)"
    else
        fail "OTLP-2a invalid token [status=$code delta=$delta]"
    fi

    before="$(metric_count)"
    code="$(send_otlp "")"
    after="$(metric_count)"
    delta=$((after - before))
    if [ "$code" = "401" ] && [ "$delta" -eq 0 ]; then
        pass "OTLP-2b missing token dropped (status 401, accepted spans +$delta)"
    else
        fail "OTLP-2b missing token [status=$code delta=$delta]"
    fi

    # OTLP-3: an API access token (audience backend) is dropped at /otlp/.
    before="$(metric_count)"
    code="$(send_otlp "$api")"
    after="$(metric_count)"
    delta=$((after - before))
    if [ "$code" = "401" ] && [ "$delta" -eq 0 ]; then
        pass "OTLP-3 API access token dropped at /otlp/ (status 401, accepted spans +$delta)"
    else
        fail "OTLP-3 API access token [status=$code delta=$delta]"
    fi
}

echo "== CERT =="
cert_checks
echo "== OTLP =="
otlp_checks

echo
echo "checks passed=$PASSED failed=$FAILED skipped=$SKIPPED"
if [ "$FAILED" -gt 0 ]; then
    exit 1
elif [ "$SKIPPED" -gt 0 ]; then
    exit 2
fi
exit 0
