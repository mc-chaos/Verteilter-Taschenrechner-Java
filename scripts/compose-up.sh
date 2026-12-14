#!/usr/bin/env bash
set -euo pipefail

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"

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
export "${spring_ds_var?}"
require ARTEMIS_USER
require ARTEMIS_PASSWORD
spring_amq_var="SPRING_ARTEMIS_PASSWORD"
printf -v "$spring_amq_var" '%s' "$ARTEMIS_PASSWORD"
export "${spring_amq_var?}"

# The Java services must trust the step-ca root behind the IdP certificate.
# Only commands that (re)create containers need the combined truststores.
case " $* " in
  *" up "*|*" start "*|*" restart "*)
    "$script_dir/service-truststore.sh"
    ;;
esac

# mTLS leaves for the workloads live 24 h, so `up` renews them when the
# step-ca is already running. On the first start step-ca starts in the same
# command; run scripts/mtls-init.sh once it is healthy.
case " $* " in
  *" up "*)
    step_ca_running=$(podman ps --format '{{.Names}}' 2>/dev/null || true)
    case "$step_ca_running" in
      *step-ca*)
        "$script_dir/mtls-init.sh"
        ;;
      *)
        echo "step-ca is not running; skip mTLS renewal (scripts/mtls-init.sh)" >&2
        ;;
    esac
    ;;
esac

exec podman compose -f podman-compose.yml "$@"
