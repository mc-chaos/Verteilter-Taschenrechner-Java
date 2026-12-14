#!/usr/bin/env bash
# M4 browser login and session tests (TASK-34.7.10.2).
#
#   run.sh selfcheck   assertion counter-check, no stack needed
#   run.sh browser     browser suite against the running HTTPS stack
#   run.sh transport   full-stack parallel isolation and SOAP-hop proof
#   run.sh all         selfcheck and browser (default)
#
# Environment (see resources/m4_variables.resource):
#   M4_BASE_URL               default https://localhost:8443
#   IDP_TEST_USER             synthetic IdP user, default user1@example.com
#   IDP_TEST_PASSWORD         required for the browser suite
#   M4_ACCESS_TOKEN_LIFETIME  access-token lifetime of the frontend client
#   M4_FRONTEND_CONTAINER     default task-34-authentication_frontend_1
#   M4_WEBUI_CONTAINER        default task-34-authentication_webui_1
#
# The browser suite restarts the frontend and the WebUI container; do not run
# it concurrently with another lane on the same stack.
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd -P)"
SUITE_DIR="$WT_ROOT/tests/e2e/m4"
OUT="$WT_ROOT/tmp/robot-m4"
VENV="${M4_VENV:-$WT_ROOT/tmp/m4browser/venv}"
ROBOT="$VENV/bin/robot"
MODE="${1:-all}"

if [ ! -x "$ROBOT" ]; then
    echo "robot not found at $ROBOT" >&2
    echo "Create it with:" >&2
    echo "  python3 -m venv $VENV" >&2
    echo "  $VENV/bin/pip install -r $WT_ROOT/tests/requirements.txt" >&2
    echo "  $VENV/bin/rfbrowser init" >&2
    exit 2
fi

mkdir -p "$OUT"

run_selfcheck() {
    echo "== assertion self-check =="
    "$ROBOT" --outputdir "$OUT/selfcheck" "$SUITE_DIR/assertion_selfcheck.robot"
    local rc=$?
    echo "selfcheck exit=$rc"
    return $rc
}

run_browser() {
    if [ -z "${IDP_TEST_PASSWORD:-}" ]; then
        echo "IDP_TEST_PASSWORD is not set; refusing to run the browser suite" >&2
        return 2
    fi
    echo "== browser login and session suite against ${M4_BASE_URL:-https://localhost:8443} =="
    "$ROBOT" --outputdir "$OUT/browser" "$SUITE_DIR/login_session.robot"
    local rc=$?
    echo "browser exit=$rc"
    return $rc
}

run_transport() {
    if [ -z "${M4_USER1_PASSWORD:-}" ] || [ -z "${M4_USER2_PASSWORD:-}" ] \
        || [ -z "${M4_ADMIN_PASSWORD:-}" ]; then
        echo "M4_USER1_PASSWORD, M4_USER2_PASSWORD and M4_ADMIN_PASSWORD are required" >&2
        return 2
    fi
    echo "== full-stack transport proof against ${M4_BASE_URL:-https://localhost:8443} =="
    "$ROBOT" --outputdir "$OUT/transport" "$SUITE_DIR/transport_e2e.robot"
    local rc=$?
    echo "transport exit=$rc"
    return $rc
}

rc=0
case "$MODE" in
    selfcheck) run_selfcheck || rc=$? ;;
    browser)   run_browser || rc=$? ;;
    transport) run_transport || rc=$? ;;
    all)
        run_selfcheck || rc=$?
        run_browser || rc=$?
        ;;
    *)
        echo "usage: $0 [selfcheck|browser|transport|all]" >&2
        exit 2
        ;;
esac
exit $rc
