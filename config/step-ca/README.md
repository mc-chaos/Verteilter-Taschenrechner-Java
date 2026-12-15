# step-ca configuration

Development certificate authority for the compose stack. step-ca runs as
its own hardened container, issues short-lived leaf certificates through a
JWK provisioner (no ACME), and provides the trust anchor for nginx, the
IdP upstream check, scripts and browser tests (ADR-011, NFR-27, NFR-28).

## Versioned files

- `leaf-profile.json` - X.509 leaf profile applied to every provisioner:
  default and maximum lifetime 24 h, minimum 1 h. The init script merges it
  into the provisioner `options.x509` of the CA configuration.

## Unversioned operator material (invariant I7)

Everything secret lives below `secrets/`, which is gitignored and excluded
from the container build context (`.containerignore`):

```text
secrets/
  step-ca/
    ca-password              CA password, mode 0600
    config/ca.json           CA configuration (contains the encrypted JWK key)
    certs/root_ca.crt        trust anchor (public)
    certs/intermediate_ca.crt
    secrets/                 CA keys, mode 0600
    db/                      step-ca database
  provisioner/
    stepca-provisioner.key:  JWK provisioner private key, mode 0400
```

`scripts/step-ca-init.sh` creates this tree once. It generates the CA
password, runs `step ca init`, adds the `renewal` JWK provisioner from a
generated public key, applies `leaf-profile.json` and sets the modes. Re-run
it after changing the profile; it does not overwrite an existing CA.

### Provisioner-key mount contract (interface with TASK-34.7.2)

`secrets/provisioner/stepca-provisioner.key` is the plaintext EC private key
(PEM) of the `renewal` JWK provisioner. It is mounted read-only into the
`webui` container at `/run/secrets/stepca-provisioner.key:ro`, mode 0400,
owned by the dedicated renewal-daemon UID 10001. The nginx user must not be
able to read it; only the renewal daemon runs under UID 10001.

The init script hands the key to UID 10001: `chown` when run as root,
`podman unshare chown` in rootless mode. The CA password reaches step-ca
read-only through the operator directory mount at `/home/step/ca-password`;
no secret reaches the repository or an image.

## Proof

With the stack up:

```bash
NETWORK="${NETWORK:-task-34-authentication_calc-net}"

# health inside the compose network
podman run --rm --userns=keep-id --user 1000:1000 \
  --network "$NETWORK" -v "$PWD/secrets/step-ca/certs:/certs:ro" \
  --entrypoint step docker.io/smallstep/step-ca:0.28.1 \
  ca health --ca-url https://step-ca:9000 --root /certs/root_ca.crt

# issue a 24 h leaf for the WebUI through the admin provisioner
mkdir -p .tmp
podman run --rm --network "$NETWORK" --user 0:0 \
  -v "$PWD/secrets/step-ca:/home/step:ro,z" -v "$PWD/.tmp:/out:rw,z" \
  --entrypoint step docker.io/smallstep/step-ca:0.28.1 \
  ca certificate webui.test /out/webui.crt /out/webui-key \
  --ca-url https://step-ca:9000 --root /home/step/certs/root_ca.crt \
  --provisioner admin@dev --password-file /home/step/ca-password
openssl x509 -in .tmp/webui.crt -noout -dates
```

Use lowercase `:z` for mounts shared with a running service; an uppercase
`:Z` relabels the tree and locks the running step-ca out of its database.

The `renewal` provisioner holds only the public key; the CA never needs the
private part. Renewal itself is implemented in TASK-34.7.2. If token-based
renewal is not usable, `step ca renew` authenticates by mTLS with the
existing leaf certificate, so the trust anchor still works; that is the
documented fallback for the unspiked renewal daemon.
