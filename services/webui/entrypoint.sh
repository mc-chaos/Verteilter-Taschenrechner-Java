#!/bin/sh
# WebUI entry point: TLS material, nginx and the certificate renewal daemon.
#
# Invariant I7: the step-ca provisioner key is a read-only mount at
# /run/secrets/stepca-provisioner.key, mode 0400, owned by the dedicated
# renewal UID 10001. Only the renewal daemon runs as that UID. nginx runs as
# root (master) with workers under the nginx user, which cannot read the key.
#
# Renewal runs as UID 10001, but signalling the root-owned nginx master needs
# root. The renewal daemon therefore writes a reload request and this
# supervisor (root) turns it into `nginx -s reload`. That is the
# permission-correct form of the ADR-011 intent
# `step ca renew --daemon --exec "nginx -s reload"` under the UID split the
# fine concept requires.
set -eu

KEY="/run/secrets/stepca-provisioner.key"
ROOT_CA=/run/secrets/stepca-root.crt
TLS_DIR=/run/nginx-tls
CERT=$TLS_DIR/tls.crt
CERT_KEY="$TLS_DIR/tls.key"
RELOAD_REQUEST=/tmp/nginx-reload-requested
RENEWAL_UID=10001
CA_URL=${STEP_CA_URL:-https://step-ca:9000}
PROVISIONER=${STEP_CA_PROVISIONER:-renewal}
CERT_NAME=${STEP_CA_CERT_NAME:-webui}
CERT_SANS=${STEP_CA_CERT_SANS:-webui localhost}
RENEW_EXPIRES_IN=${STEP_CA_RENEW_EXPIRES_IN:-8h}
RENEW_INTERVAL=${STEP_CA_RENEW_INTERVAL:-3600}

log() { printf '%s webui-entrypoint: %s\n' "$(date -u +%Y-%m-%dT%H:%M:%SZ)" "$*" >&2; }
die() { log "ERROR: $*"; exit 1; }

[ -r "$ROOT_CA" ] || die "step-ca trust anchor missing at $ROOT_CA"
[ -r "$KEY" ] || die "provisioner key not readable by the renewal daemon at $KEY"

# The key is mounted read-only, so the contract is verified, not changed.
key_mode=$(stat -c '%a' "$KEY")
key_owner=$(stat -c '%u' "$KEY")
[ "$key_mode" = "400" ] || die "provisioner key mode is $key_mode, expected 400"
[ "$key_owner" = "$RENEWAL_UID" ] || die "provisioner key owner is UID $key_owner, expected $RENEWAL_UID"

# chown after the mode is set: the container has CAP_CHOWN but no CAP_FOWNER,
# so a chmod on the already re-owned directory would fail.
install -d -m 0755 "$TLS_DIR"
chown "$RENEWAL_UID:$RENEWAL_UID" "$TLS_DIR"

# Run one command as the renewal daemon UID. The image defines the matching
# user, so BusyBox su needs no password lookup.
as_renewal() {
  su -s /bin/sh -c "$1" renewal
}

SAN_ARGS=""
for san in $CERT_SANS; do
  SAN_ARGS="$SAN_ARGS --san $san"
done

issue_certificate() {
  log "issuing a leaf certificate for $CERT_NAME ($CERT_SANS)"
  # shellcheck disable=SC2086
  renewal_output=$(as_renewal "step ca token $CERT_NAME$SAN_ARGS --issuer $PROVISIONER --key $KEY --ca-url $CA_URL --root $ROOT_CA")
  as_renewal "step ca certificate $CERT_NAME $CERT $CERT_KEY --token $renewal_output --ca-url $CA_URL --root $ROOT_CA"
  as_renewal "chmod 0644 $CERT"
  # nginx runs without CAP_DAC_OVERRIDE, so the TLS key must be readable via
  # its owner (root) while the renewal daemon keeps group read access.
  chown "0:$RENEWAL_UID" "$CERT_KEY"
  chmod 0640 "$CERT_KEY"
}

renew_loop() {
  while :; do
    before=$(sha256sum "$CERT" | cut -d' ' -f1)
    if as_renewal "step ca renew $CERT $CERT_KEY --ca-url $CA_URL --root $ROOT_CA --expires-in $RENEW_EXPIRES_IN"; then
      after=$(sha256sum "$CERT" | cut -d' ' -f1)
      if [ "$before" != "$after" ]; then
        log "certificate renewed, requesting an nginx reload"
        touch "$RELOAD_REQUEST"
      fi
    else
      log "WARN: certificate renewal failed, retrying in ${RENEW_INTERVAL}s"
    fi
    sleep "$RENEW_INTERVAL"
  done
}

[ -s "$CERT" ] && [ -s "$CERT_KEY" ] || issue_certificate

nginx -g 'daemon off;' &
NGINX_PID=$!
renew_loop &
RENEW_PID=$!

stopping=0
cleanup() {
  [ "$stopping" -eq 0 ] || return 0
  stopping=1
  log "stopping nginx and the renewal daemon"
  kill "$RENEW_PID" 2>/dev/null || true
  nginx -s quit 2>/dev/null || kill "$NGINX_PID" 2>/dev/null || true
  wait "$RENEW_PID" 2>/dev/null || true
  wait "$NGINX_PID" 2>/dev/null || true
  exit 0
}
trap cleanup TERM INT

while kill -0 "$NGINX_PID" 2>/dev/null; do
  # The renewal daemon rewrites the TLS key, which resets ownership and mode.
  # Restore them before nginx reads the key on reload.
  if [ -e "$CERT_KEY" ] && [ "$(stat -c '%u:%g:%a' "$CERT_KEY")" != "0:$RENEWAL_UID:640" ]; then
    chown "0:$RENEWAL_UID" "$CERT_KEY" 2>/dev/null || true
    chmod 0640 "$CERT_KEY" 2>/dev/null || true
  fi
  if [ -e "$RELOAD_REQUEST" ]; then
    rm -f "$RELOAD_REQUEST" || true
    if nginx -t; then
      nginx -s reload
    else
      log "ERROR: nginx configuration test failed, not reloading"
    fi
  fi
  sleep 1
done

wait "$NGINX_PID"
