#!/usr/bin/env bash
# M5 acceptance harness (TASK-40.1).
#
#   run.sh selfcheck   helper counter-check, no stack needed
#   run.sh rounds      four Playwright rounds against the running stack
#   run.sh all         selfcheck and rounds (default)
#
# Environment (see resources/m5_variables.resource):
#   M5_BASE_URL          default https://localhost:8443
#   IDP_TEST_USER        synthetic IdP user, default user1@example.com
#   IDP_TEST_PASSWORD    required for the rounds
#   M5_SEED              empty: fresh operands; numeric: reproduce a run
#   M5_MAX_OPERAND       upper bound of the drawn operands, default 100
#   M5_RESULT_DIR        default tmp/m5-acceptance (rounds.jsonl lives there)
#
# The rounds need a running compose stack and the dev CA trusted by the
# browser context (ignoreHTTPSErrors is set for the browser context only).
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd -P)"
SUITE_DIR="$WT_ROOT/tests/e2e/m5"
OUT="$WT_ROOT/tmp/robot-m5"
VENV="${M5_VENV:-$WT_ROOT/tmp/m5/venv}"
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
    echo "== acceptance harness self-check =="
    "$ROBOT" --outputdir "$OUT/selfcheck" "$SUITE_DIR/assertion_selfcheck.robot"
    local rc=$?
    echo "selfcheck exit=$rc"
    return $rc
}

run_rounds() {
    if [ -z "${IDP_TEST_PASSWORD:-}" ]; then
        echo "IDP_TEST_PASSWORD is not set; refusing to run the rounds" >&2
        return 2
    fi
    echo "== four acceptance rounds against ${M5_BASE_URL:-the BASE_URL from resources/m5_variables.resource} =="
    "$ROBOT" --outputdir "$OUT/rounds" "$SUITE_DIR/acceptance_rounds.robot"
    local rc=$?
    echo "rounds exit=$rc"
    echo "round records: ${M5_RESULT_DIR:-tmp/m5-acceptance}/rounds.jsonl"
    return $rc
}

rc=0
case "$MODE" in
    selfcheck) run_selfcheck || rc=$? ;;
    rounds)    run_rounds || rc=$? ;;
    all)
        run_selfcheck || rc=$?
        run_rounds || rc=$?
        ;;
    *)
        echo "usage: $0 [selfcheck|rounds|all]" >&2
        exit 2
        ;;
esac
exit $rc
