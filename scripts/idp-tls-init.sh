#!/usr/bin/env bash
# Issues the IdP (Rauthy) TLS leaf certificate from the development step-ca.
#
# The certificate carries the SANs the stack needs: `idp` for the verified
# nginx upstream (proxy_ssl_name idp) and `localhost` for local checks. It is
# unversioned operator material (invariant I7): secrets/idp/tls is gitignored
# and excluded from every build context.
#
# The script is idempotent: an existing certificate with more than one hour
# left is kept. Re-run it after the step-ca is healthy; the 24 h leaf profile
# means it must be re-run at least daily, like the WebUI renewal.
#
# Usage: scripts/idp-tls-init.sh
set -euo pipefail

project_root=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
step_ca_dir=${STEP_CA_DIR:-$project_root/secrets/step-ca}
out_dir=${IDP_TLS_DIR:-$project_root/secrets/idp/tls}
step_ca_image=${STEP_CA_IMAGE:-docker.io/smallstep/step-ca:0.28.1}
network=${NETWORK:-task-34-authentication_calc-net}
ca_url=${CA_URL:-https://step-ca:9000}
certname=tls.crt
keyname="tls.${KEY_SUFFIX:-key}"
certfile="$out_dir/$certname"
privfile="$out_dir/$keyname"

mkdir -p "$out_dir"

if [ -f "$certfile" ] && [ -f "$privfile" ] && openssl x509 -checkend 3600 -noout -in "$certfile" >/dev/null 2>&1; then
  echo "Keeping the existing IdP certificate in $out_dir"
  exit 0
fi

echo "Issuing the IdP certificate from $ca_url"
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
  ca certificate idp "/out/$certname" "/out/$keyname" \
  --ca-url "$ca_url" \
  --root /home/step/certs/root_ca.crt \
  --provisioner admin@dev \
  --password-file /home/step/ca-password \
  --san idp \
  --san localhost \
  "${force_args[@]}"

chmod 0600 "$privfile"
echo "IdP certificate ready: $certfile (private key mode 0600)"
