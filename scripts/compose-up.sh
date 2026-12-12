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
spring_ds_var="SPRING_DATASOURCE_PASSWORD"
printf -v "$spring_ds_var" '%s' "$H2_PASSWORD"
export "$spring_ds_var"
require ARTEMIS_USER
require ARTEMIS_PASSWORD
spring_amq_var="SPRING_ARTEMIS_PASSWORD"
printf -v "$spring_amq_var" '%s' "$ARTEMIS_PASSWORD"
export "$spring_amq_var"

exec podman compose -f podman-compose.yml "$@"
