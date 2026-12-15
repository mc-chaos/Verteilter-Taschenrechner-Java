#!/usr/bin/env bash
# Issues the mTLS leaf certificates of the compose workloads from the
# development step-ca.
#
# Every workload gets its own leaf with the service name as SAN and CN:
# frontend, backend and the four operator services. `step ca certificate`
# writes the full chain (leaf plus intermediate) to tls.crt; the private key
# goes next to it. Both live under secrets/mtls/<service>/ - unversioned
# operator material (invariant I7), gitignored and excluded from every build
# context by .containerignore.
#
# The script is idempotent: an existing certificate with more than one hour
# left is kept only if it still verifies against the current step-ca root;
# otherwise it is reissued. The 24 h leaf profile means it must be re-run at
# least daily.
# After a renewal the JVM services must be restarted so they read the new
# leaf; a running process keeps the certificate it loaded at start.
#
# File modes: key 0600, certificate 0644. The frontend and backend containers
# use keep-id, so the invoking user's ownership is enough. The operator
# services run as container UID 1001 without keep-id; their keys are chowned
# to 1001:1001 in the podman user namespace, the same pattern as
# step-ca-init.sh for the renewal provisioner key.
#
# Usage: scripts/mtls-init.sh
set -euo pipefail

project_root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
step_ca_dir=${STEP_CA_DIR:-$project_root/secrets/step-ca}
out_root=${MTLS_DIR:-$project_root/secrets/mtls}
step_ca_image=${STEP_CA_IMAGE:-docker.io/smallstep/step-ca:0.28.1}
compose_project=${COMPOSE_PROJECT_NAME:-$(basename "$project_root")}
network=${NETWORK:-${compose_project}_calc-net}
root_ca=$step_ca_dir/certs/root_ca.crt
ca_url=${CA_URL:-https://step-ca:9000}
operator_uid=${OPERATOR_UID:-1001}
certname=tls.crt
keyname="tls.${KEY_SUFFIX:-key}"

if ! command -v openssl >/dev/null 2>&1; then
  echo "Error: openssl is required to inspect and issue the mTLS certificates" >&2
  exit 1
fi


workloads=(frontend backend operator-add operator-sub operator-mul operator-div)

for workload in "${workloads[@]}"; do
  out_dir="$out_root/$workload"
  certfile="$out_dir/$certname"
  privfile="$out_dir/$keyname"

  mkdir -p "$out_dir"

  if [ -f "$certfile" ] && [ -f "$privfile" ] && [ -f "$root_ca" ] &&
    openssl x509 -checkend 3600 -noout -in "$certfile" >/dev/null 2>&1 &&
    # tls.crt holds leaf plus intermediate, so the chain must be passed as
    # untrusted input; without it every run reissued (F3 idempotence).
    openssl verify -CAfile "$root_ca" -untrusted "$certfile" "$certfile" >/dev/null 2>&1; then
    echo "Keeping the existing $workload certificate"
    continue
  fi

  echo "Issuing the $workload certificate from $ca_url"
  # Without a TTY step cannot answer the overwrite prompt for existing files
  # ("error allocating terminal"), so force the overwrite only then (F3).
  force_args=()
  if [ -e "$certfile" ] || [ -e "$privfile" ]; then
    force_args+=(--force)
  fi
  podman run --rm --network "$network" --user 0:0 \
    -v "$step_ca_dir:/home/step:ro,z" \
    -v "$out_dir:/out:rw,z" \
    --entrypoint step "$step_ca_image" \
    ca certificate "$workload" "/out/$certname" "/out/$keyname" \
    --ca-url "$ca_url" \
    --root /home/step/certs/root_ca.crt \
    --provisioner admin@dev \
    --password-file /home/step/ca-password \
    --san "$workload" \
    "${force_args[@]}"

  chmod 0644 "$certfile"
  case "$workload" in
    operator-*)
      if [ "$(id -u)" -eq 0 ]; then
        chown "$operator_uid:$operator_uid" "$privfile"
        chmod 0600 "$privfile"
      else
        podman unshare chown "$operator_uid:$operator_uid" "$privfile"
        podman unshare chmod 0600 "$privfile"
      fi
      ;;
    *)
      chmod 0600 "$privfile"
      ;;
  esac
  echo "$workload certificate ready (key mode 0600)"
done
