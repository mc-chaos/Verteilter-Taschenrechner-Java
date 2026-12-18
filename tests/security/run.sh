#!/usr/bin/env bash
# Runs the M4 certificate, telemetry, mTLS and API token checks
# (TASK-34.7.10.3, TASK-70). See README.md for the proven checks.
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
rc=0

# The worst outcome wins: a real failure (1) must not be overwritten by a
# later skip (2). A skip only counts when nothing failed before.
run_suite() {
    bash "$1"
    local status=$?
    if [ "$status" -ne 0 ]; then
        if [ "$status" -eq 2 ]; then
            [ "$rc" -eq 0 ] && rc=2
        else
            rc=$status
        fi
    fi
}

run_suite "$WT_ROOT/tests/security/cert_telemetry.sh"
run_suite "$WT_ROOT/tests/security/mtls_negative.sh"
run_suite "$WT_ROOT/tests/security/api_token_checks.sh"

exit $rc
