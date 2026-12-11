#!/usr/bin/env bash
set -euo pipefail

require() {
  local name=$1
  if [ -z "${!name:-}" ]; then
    printf 'required variable %s is missing\n' "$name" >&2
    exit 1
  fi
}

require H2_PASSWORD
require ARTEMIS_USER
require ARTEMIS_PASSWORD

exec podman compose -f podman-compose.yml "$@"
