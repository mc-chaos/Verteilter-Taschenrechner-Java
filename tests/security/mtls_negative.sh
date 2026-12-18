#!/usr/bin/env bash
# mTLS negative checks for M4 (TASK-70).
#
# Runs against the started task stack and proves that the internal service
# endpoints refuse a request without a client certificate or with a client
# certificate from a foreign CA, and that an invalid service token is
# rejected even over a valid mTLS connection:
#
#   MTLS-1  the WebUI client certificate is accepted (positive control)
#   MTLS-2  no client certificate: the TLS handshake fails
#   MTLS-3  a self-signed client certificate: the TLS handshake fails
#   MTLS-4  operator service: missing bearer token is rejected (401)
#   MTLS-5  operator service: an invalid bearer token is rejected (401)
#   MTLS-6  frontend: an invalid bearer token is rejected (401)
#   MTLS-7  operator service: a valid service token is accepted (200)
#   MTLS-8  operator service: a tampered copy of that token is rejected (401)
#
# Certificate verification is never disabled (invariant I8): every request
# pins the step-ca root with --cacert.
#
# Exit 0 = every check passed, 1 = at least one failed, 2 = skipped because
# the stack or the unversioned operator material is not available.
#
# Environment:
#   M4_DEV_CA            default secrets/step-ca/certs/root_ca.crt
#   M4_BASE_URL          default https://localhost:8443
#   M4_BACKEND_CONF      default secrets/idp/backend.conf (valid service token)
#   CONTAINER_CMD        podman if available, else docker
#   M4_WEBUI_CONTAINER   default task-34-authentication_webui_1
set -uo pipefail

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
cd "$WT_ROOT" || { echo "cannot enter worktree root $WT_ROOT" >&2; exit 1; }

DEV_CA="${M4_DEV_CA:-secrets/step-ca/certs/root_ca.crt}"
BASE_URL="${M4_BASE_URL:-https://localhost:8443}"
BACKEND_CONF="${M4_BACKEND_CONF:-secrets/idp/backend.conf}"
WEBUI_CONTAINER="${M4_WEBUI_CONTAINER:-task-34-authentication_webui_1}"
if [ -z "${CONTAINER_CMD:-}" ]; then
    if command -v podman >/dev/null 2>&1; then CONTAINER_CMD=podman
    elif command -v docker >/dev/null 2>&1; then CONTAINER_CMD=docker
    else CONTAINER_CMD=; fi
fi

TMP="$WT_ROOT/tmp/security"
mkdir -p "$TMP"
# F3: every run gets its own scratch directory and its own container paths,
# so two parallel runs cannot overwrite or delete each other's material.
RUN_DIR="$(mktemp -d "$TMP/task70-run.XXXXXX")" \
    || { echo "cannot create a scratch directory under $TMP" >&2; exit 1; }
RUN_ID="${RUN_DIR##*/task70-run.}"
PASSED=0
FAILED=0
SKIPPED=0

pass() { PASSED=$((PASSED + 1)); echo "PASS $*"; }
fail() { FAILED=$((FAILED + 1)); echo "FAIL $*"; }
skip() { SKIPPED=$((SKIPPED + 1)); echo "SKIP $*"; }

check() { # id what detail
    local id="$1" what="$2" detail="${3:-}"
    if [ -n "$detail" ]; then
        fail "$id $what [$detail]"
    else
        pass "$id $what"
    fi
}

# The throwaway rogue key lives only under the gitignored tmp/ scratch path
# and is created with mode 0600; it never enters the repository.
CA_IN_CONTAINER="/tmp/task70-$RUN_ID-ca.crt"
ROGUE_CERT_IN_CONTAINER="/tmp/task70-$RUN_ID-rogue.crt"
ROGUE_KEY_IN_CONTAINER="/tmp/task70-$RUN_ID-rogue.key"
OPERATOR_BEARER_IN_CONTAINER="/tmp/task70-$RUN_ID-operator-bearer"
TAMPERED_BEARER_IN_CONTAINER="/tmp/task70-$RUN_ID-operator-bearer-tampered"

# cleanup is not called directly but from the EXIT trap below (and INT/TERM
# exit through it), which ShellCheck cannot see - hence SC2329 is disabled
# with reason instead of removing a function the trap still needs.
# shellcheck disable=SC2329
cleanup() {
    if [ -n "${CONTAINER_CMD:-}" ] && [ -n "${WEBUI_CONTAINER:-}" ]; then
        "$CONTAINER_CMD" exec "$WEBUI_CONTAINER" sh -c \
            "rm -f $CA_IN_CONTAINER $ROGUE_CERT_IN_CONTAINER $ROGUE_KEY_IN_CONTAINER $OPERATOR_BEARER_IN_CONTAINER $TAMPERED_BEARER_IN_CONTAINER" \
            >/dev/null 2>&1 || true
    fi
    # F3: delete only this run's scratch directory, never the whole area.
    if [ -n "${RUN_DIR:-}" ] && [ -d "$RUN_DIR" ]; then
        find "$RUN_DIR" -depth -delete 2>/dev/null || true
    fi
}
trap cleanup EXIT
# SIGKILL cannot be trapped; INT/TERM exit through the EXIT trap instead.
trap 'exit 130' INT TERM

mtls_checks() {
    if [ -z "$CONTAINER_CMD" ]; then
        skip "MTLS no container runtime available"
        return
    fi
    if ! "$CONTAINER_CMD" inspect "$WEBUI_CONTAINER" >/dev/null 2>&1; then
        skip "MTLS WebUI container $WEBUI_CONTAINER is not running"
        return
    fi
    if [ ! -f "$DEV_CA" ]; then
        skip "MTLS dev CA not found at $DEV_CA"
        return
    fi
    if ! "$CONTAINER_CMD" exec "$WEBUI_CONTAINER" test -f /run/nginx-tls/tls.crt; then
        skip "MTLS WebUI client certificate is not present in $WEBUI_CONTAINER"
        return
    fi
    if ! command -v openssl >/dev/null 2>&1; then
        skip "MTLS openssl is not available for the rogue certificate"
        return
    fi

    # A client certificate from a foreign, self-signed CA.
    if ! openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=rogue-client \
            -keyout "$RUN_DIR/rogue.key" -out "$RUN_DIR/rogue.crt" \
            >/dev/null 2>&1; then
        skip "MTLS could not generate the rogue client certificate"
        return
    fi
    chmod 0600 "$RUN_DIR/rogue.key"

    # The stack's secret mounts are not readable through podman exec in every
    # setup, so the CA and the rogue material are streamed into the writable
    # /tmp of the container.
    "$CONTAINER_CMD" exec -i "$WEBUI_CONTAINER" sh -c "cat > $CA_IN_CONTAINER" < "$DEV_CA" \
        || { skip "MTLS could not copy the CA into $WEBUI_CONTAINER"; return; }
    "$CONTAINER_CMD" exec -i "$WEBUI_CONTAINER" sh -c "cat > $ROGUE_CERT_IN_CONTAINER" \
        < "$RUN_DIR/rogue.crt" \
        || { skip "MTLS could not copy the rogue certificate"; return; }
    "$CONTAINER_CMD" exec -i "$WEBUI_CONTAINER" sh -c "cat > $ROGUE_KEY_IN_CONTAINER" \
        < "$RUN_DIR/rogue.key" \
        || { skip "MTLS could not copy the rogue key"; return; }

    # A valid operator service token for the positive control. It needs the
    # unversioned backend client secret and a reachable IdP; without it the
    # 401 cases below could pass for the wrong reason (e.g. a broken route).
    #
    # F7: missing material (curl, jq, the backend conf or its secret) skips
    # MTLS-7/8 with a clear reason, while present material that yields no
    # token (IdP down, secret or scope wrong) fails them - a broken token
    # request must not degrade the checks to a skip.
    # F8: the client secret is fed to curl over stdin (--data-urlencode
    # client_secret@-), so it never shows up in the process list.
    local operator_bearer="" tampered_bearer=""
    local auth_skip_reason="" auth_fail_reason=""
    if ! command -v curl >/dev/null 2>&1; then
        auth_skip_reason="curl is not available on the host"
    elif ! command -v jq >/dev/null 2>&1; then
        auth_skip_reason="jq is not available"
    elif [ ! -e "$BACKEND_CONF" ]; then
        auth_skip_reason="$BACKEND_CONF with IDP_BACKEND_CLIENT_SECRET is missing"
    elif [ ! -r "$BACKEND_CONF" ]; then
        # F4: an existing but unreadable conf is present material: FAIL.
        auth_fail_reason="$BACKEND_CONF exists but is not readable"
    else
        # F1: no `set -a`. The sourced value is captured and unset right away,
        # so it never reaches the environment of the curl or other children.
        local conf_status=0
        set +u
        # shellcheck disable=SC1090
        . "$BACKEND_CONF" || conf_status=$?
        set -u
        local idp_client_credential="${IDP_BACKEND_CLIENT_SECRET:-}"
        unset IDP_BACKEND_CLIENT_SECRET
        if [ "$conf_status" -ne 0 ]; then
            # F4: a failed source is a failure, not "secret not set".
            auth_fail_reason="sourcing $BACKEND_CONF failed (exit $conf_status)"
        elif [ -z "$idp_client_credential" ]; then
            auth_skip_reason="IDP_BACKEND_CLIENT_SECRET is not set in $BACKEND_CONF"
        else
            local auth_endpoint="$BASE_URL/auth/v1/oidc/token"
            local auth_response="" curl_status=0 oauth_error=""
            # F2: stderr is captured too, and the curl exit code (plus the
            # OAuth error code, if any) ends up in the FAIL message.
            auth_response="$(printf '%s' "$idp_client_credential" \
                | curl -sS --cacert "$DEV_CA" -X POST "$auth_endpoint" \
                    --data-urlencode grant_type=client_credentials \
                    --data-urlencode scope=operator:invoke \
                    --data-urlencode resource=operator-service \
                    --data-urlencode client_id=backend \
                    --data-urlencode client_secret@- 2>&1)" || curl_status=$?
            if [ "$curl_status" -eq 0 ]; then
                operator_bearer="$(printf '%s' "$auth_response" | jq -r '.access_token // empty' 2>/dev/null)"
            fi
            if [ -n "$operator_bearer" ]; then
                tampered_bearer="${operator_bearer}x"
            else
                oauth_error="$(printf '%s' "$auth_response" | jq -r '.error // empty' 2>/dev/null || true)"
                auth_fail_reason="the token request at $auth_endpoint returned no access token (curl exit $curl_status${oauth_error:+, oauth error $oauth_error})"
            fi
        fi
    fi
    if [ -n "$operator_bearer" ]; then
        printf '%s' "$operator_bearer" | "$CONTAINER_CMD" exec -i "$WEBUI_CONTAINER" \
            sh -c "umask 077; cat > $OPERATOR_BEARER_IN_CONTAINER"
        printf '%s' "$tampered_bearer" | "$CONTAINER_CMD" exec -i "$WEBUI_CONTAINER" \
            sh -c "umask 077; cat > $TAMPERED_BEARER_IN_CONTAINER"
    fi

    local out
    # Intentional single quotes so the variables expand inside the sh -c subshell.
    # shellcheck disable=SC2016
    out="$("$CONTAINER_CMD" exec "$WEBUI_CONTAINER" sh -c '
        K="/run/nginx-tls/tls.key"
        CA='"$CA_IN_CONTAINER"'
        C=/run/nginx-tls/tls.crt
        RK='"$ROGUE_KEY_IN_CONTAINER"'
        RC='"$ROGUE_CERT_IN_CONTAINER"'
        BEARERF='"$OPERATOR_BEARER_IN_CONTAINER"'
        TAMPEREDF='"$TAMPERED_BEARER_IN_CONTAINER"'
        FE=https://frontend:8080
        OP=https://operator-add:8082
        BODY="{\"a\":\"2\",\"b\":\"3\",\"operator\":\"add\"}"

        code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
            -w "%{http_code}" "$FE/api/csrf")
        echo "mtls-positive $code"

        curl -sS --cacert "$CA" -o /dev/null "$FE/api/csrf" >/dev/null 2>&1
        echo "mtls-missing-cert $?"

        curl -sS --cacert "$CA" --cert "$RC" --key "$RK" -o /dev/null \
            "$FE/api/csrf" >/dev/null 2>&1
        echo "mtls-rogue-cert $?"

        code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
            -w "%{http_code}" -X POST -H "Content-Type: application/json" \
            -d "$BODY" "$OP/calculate")
        echo "operator-missing-token $code"

        code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
            -w "%{http_code}" -X POST -H "Authorization: Bearer x" \
            -H "Content-Type: application/json" -d "$BODY" "$OP/calculate")
        echo "operator-invalid-token $code"

        code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
            -w "%{http_code}" -H "Authorization: Bearer x" \
            "$FE/api/results/unknown")
        echo "frontend-invalid-token $code"

        BEARER=$(cat "$BEARERF" 2>/dev/null || true)
        TAMPERED=$(cat "$TAMPEREDF" 2>/dev/null || true)
        if [ -n "$BEARER" ]; then
            code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
                -w "%{http_code}" -X POST -H "Authorization: Bearer $BEARER" \
                -H "Content-Type: application/json" -d "$BODY" "$OP/calculate")
            echo "operator-valid-token $code"
        fi
        # F9: only request with a non-empty tampered token. An empty token
        # would still yield 401 and make MTLS-8 vacuously green after a
        # failed file transfer.
        if [ -n "$TAMPERED" ]; then
            code=$(curl -sS --cacert "$CA" --cert "$C" --key "$K" -o /dev/null \
                -w "%{http_code}" -X POST -H "Authorization: Bearer $TAMPERED" \
                -H "Content-Type: application/json" -d "$BODY" "$OP/calculate")
            echo "operator-tampered-token $code"
        else
            echo "operator-tampered-token empty"
        fi
    ' 2>/dev/null)"

    line() { printf '%s\n' "$out" | awk -v name="$1" '$1 == name { print $2 }'; }

    check "MTLS-1" "WebUI client certificate is accepted" \
        "$([ "$(line mtls-positive)" = "200" ] || echo "status=$(line mtls-positive)")"

    local missing rogue
    missing="$(line mtls-missing-cert)"
    if [ -n "$missing" ] && [ "$missing" != "0" ]; then
        pass "MTLS-2 request without a client certificate fails the handshake (curl exit $missing)"
    else
        fail "MTLS-2 request without a client certificate must fail [curl exit=${missing:-none}]"
    fi

    rogue="$(line mtls-rogue-cert)"
    if [ -n "$rogue" ] && [ "$rogue" != "0" ]; then
        pass "MTLS-3 self-signed client certificate is rejected (curl exit $rogue)"
    else
        fail "MTLS-3 the rogue client certificate must be rejected [curl exit=${rogue:-none}]"
    fi

    check "MTLS-4" "operator service rejects a request without a bearer token" \
        "$([ "$(line operator-missing-token)" = "401" ] || echo "status=$(line operator-missing-token)")"

    check "MTLS-5" "operator service rejects an invalid bearer token" \
        "$([ "$(line operator-invalid-token)" = "401" ] || echo "status=$(line operator-invalid-token)")"

    check "MTLS-6" "frontend rejects an invalid bearer token" \
        "$([ "$(line frontend-invalid-token)" = "401" ] || echo "status=$(line frontend-invalid-token)")"

    if [ -n "$operator_bearer" ]; then
        check "MTLS-7" "operator service accepts a valid service token over mTLS" \
            "$([ "$(line operator-valid-token)" = "200" ] || echo "status=$(line operator-valid-token)")"
        local tampered_status
        tampered_status="$(line operator-tampered-token)"
        # F9: a non-empty tampered token is required before the 401 counts.
        if [ -z "$tampered_status" ] || [ "$tampered_status" = "empty" ]; then
            fail "MTLS-8 the tampered token is empty, the expected 401 would be vacuous [status=${tampered_status:-none}]"
        elif [ "$tampered_status" = "401" ]; then
            pass "MTLS-8 operator service rejects the tampered copy of that token"
        else
            fail "MTLS-8 operator service rejects the tampered copy of that token [status=$tampered_status]"
        fi
    elif [ -n "$auth_fail_reason" ]; then
        # F7: material is present but the token request is broken: fail.
        fail "MTLS-7 operator service accepts a valid service token over mTLS [$auth_fail_reason]"
        fail "MTLS-8 operator service rejects the tampered copy of that token [no tampered token ($auth_fail_reason)]"
    else
        skip "MTLS-7/8 no valid operator token (${auth_skip_reason:-jq, $BACKEND_CONF with IDP_BACKEND_CLIENT_SECRET and a reachable IdP at $BASE_URL are needed})"
    fi
}

mtls_checks

echo
echo "checks passed=$PASSED failed=$FAILED skipped=$SKIPPED"
if [ "$FAILED" -gt 0 ]; then
    exit 1
elif [ "$SKIPPED" -gt 0 ]; then
    exit 2
fi
exit 0
