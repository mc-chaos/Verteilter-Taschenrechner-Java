#!/usr/bin/env bash
# frontend-truststore.sh - compatibility wrapper.
#
# The truststore logic lives in service-truststore.sh so that all Java
# services share one implementation; this entry point keeps the frontend-only
# invocation working.
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
exec "$script_dir/service-truststore.sh" frontend
