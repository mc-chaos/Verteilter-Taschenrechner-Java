#!/usr/bin/env bash
# Runs the M4 certificate, telemetry and API token checks
# (TASK-34.7.10.3). See README.md for the proven checks.
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
rc=0

bash "$WT_ROOT/tests/security/cert_telemetry.sh" || rc=$?
bash "$WT_ROOT/tests/security/api_token_checks.sh" || rc=$?

exit $rc
