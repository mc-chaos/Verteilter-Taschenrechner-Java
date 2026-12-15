#!/usr/bin/env bash
# Initialise the development step-ca used by the compose stack.
#
# Creates the unversioned operator material under secrets/ (invariant I7):
# the CA password, the CA configuration with a JWK provisioner, and the
# plaintext private key of the dedicated renewal provisioner. Nothing secret
# is written into the repository; secrets/ is gitignored and excluded from
# the container build context.
#
# Re-running is safe: an existing CA is kept, the leaf profile is re-applied
# and the file modes are enforced again.
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
STEP_CA_DIR="${STEP_CA_DIR:-$ROOT_DIR/secrets/step-ca}"
PROVISIONER_DIR="${PROVISIONER_DIR:-$ROOT_DIR/secrets/provisioner}"
STEP_CA_IMAGE="${STEP_CA_IMAGE:-docker.io/smallstep/step-ca:0.28.1}"
LEAF_PROFILE="${LEAF_PROFILE:-$ROOT_DIR/config/step-ca/leaf-profile.json}"
CA_NAME="${CA_NAME:-Dev CA}"
CA_DNS="${CA_DNS:-localhost webui idp step-ca}"
RENEWAL_UID="${RENEWAL_UID:-10001}"

CA_PASSWORD_FILE="$STEP_CA_DIR/ca-password"
CA_CONFIG="$STEP_CA_DIR/config/ca.json"
PROVISIONER_KEY="$PROVISIONER_DIR/stepca-provisioner.key"

require() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "ERROR: $1 is required" >&2
    exit 1
  fi
}

require podman
require python3

# Rootless podman maps the container user to a subordinate UID; keep-id maps
# it back to the invoking user so the operator files stay readable.
USERNS_ARGS=()
if [ "$(id -u)" -ne 0 ]; then
  USERNS_ARGS=(--userns=keep-id)
fi

step_run() {
  podman run --rm "${USERNS_ARGS[@]}" \
    -v "$STEP_CA_DIR:/home/step:Z" \
    -v "$CA_PASSWORD_FILE:/run/secrets/ca-password:ro,Z" \
    --entrypoint step "$STEP_CA_IMAGE" "$@"
}

has_renewal_provisioner() {
  python3 - "$CA_CONFIG" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as handle:
    ca = json.load(handle)
names = {p.get("name") for p in ca["authority"]["provisioners"]}
sys.exit(0 if "renewal" in names else 1)
PY
}

mkdir -p "$STEP_CA_DIR" "$PROVISIONER_DIR" "$STEP_CA_DIR/db"

DNS_NAMES=()
for dns in $CA_DNS; do
  DNS_NAMES+=("$dns")
done

if [ ! -f "$CA_PASSWORD_FILE" ]; then
  (umask 077 && head -c 32 /dev/urandom | base64 >"$CA_PASSWORD_FILE")
fi
chmod 0600 "$CA_PASSWORD_FILE"

if [ ! -f "$CA_CONFIG" ]; then
  echo "Initialising the CA in $STEP_CA_DIR"
  DNS_ARGS=()
  for dns in "${DNS_NAMES[@]}"; do
    DNS_ARGS+=(--dns "$dns")
  done
  step_run ca init \
    --name "$CA_NAME" \
    "${DNS_ARGS[@]}" \
    --address 0.0.0.0:9000 \
    --provisioner admin@dev \
    --password-file /run/secrets/ca-password
else
  echo "Keeping the existing CA in $STEP_CA_DIR"
fi

if [ ! -f "$PROVISIONER_KEY" ] || ! has_renewal_provisioner; then
  echo "Adding the renewal JWK provisioner"
  step_run crypto keypair /home/step/renewal-pub /home/step/renewal-key \
    --no-password --insecure
  step_run ca provisioner add renewal --type JWK \
    --public-key /home/step/renewal-pub \
    --ca-config /home/step/config/ca.json
  mv "$STEP_CA_DIR/renewal-key" "$PROVISIONER_KEY"
  rm -f "$STEP_CA_DIR/renewal-pub"
fi

echo "Applying $LEAF_PROFILE"
python3 - "$CA_CONFIG" "$LEAF_PROFILE" "${DNS_NAMES[@]}" <<'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as handle:
    ca = json.load(handle)
with open(sys.argv[2], encoding="utf-8") as handle:
    profile = json.load(handle)
for provisioner in ca["authority"]["provisioners"]:
    provisioner.setdefault("options", {}).setdefault("x509", {}).update(profile)
for name in sys.argv[3:]:
    if name not in ca["dnsNames"]:
        ca["dnsNames"].append(name)
with open(sys.argv[1], "w", encoding="utf-8") as handle:
    json.dump(ca, handle, indent=2)
    handle.write("\n")
PY

chmod 0700 "$STEP_CA_DIR" "$STEP_CA_DIR/db"
# The provisioner directory must be traversable by the renewal UID.
chmod 0755 "$PROVISIONER_DIR"
chmod 0600 "$STEP_CA_DIR"/secrets/*
# Certificates are public trust material; other containers and scripts read
# them without privileged access.
chmod 0755 "$STEP_CA_DIR/certs"
chmod 0644 "$STEP_CA_DIR"/certs/*

# Only the renewal daemon (UID 10001) may read the provisioner key.
if [ "$(id -u)" -eq 0 ]; then
  chown "$RENEWAL_UID:$RENEWAL_UID" "$PROVISIONER_KEY"
  chmod 0400 "$PROVISIONER_KEY"
else
  podman unshare chown "$RENEWAL_UID:$RENEWAL_UID" "$PROVISIONER_KEY"
  podman unshare chmod 0400 "$PROVISIONER_KEY"
fi

echo "done: start the stack with podman-compose up --build"
