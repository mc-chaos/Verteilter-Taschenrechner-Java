# Nachweis: mTLS-Laufzeitprüfungen (TASK-34.7.20)

- **Datum:** 2026-12-15 (laut `.tmp/mtls-runtime-proof.log`)
- **Branch:** `M4/task-34-authentication`
- **Commit-Basis (`git log -n 1`):**
  `92872723a6ac321dd4484b25fecee6008afd9562`
  (`9287272`, 2026-12-15 14:40:46 +0100:
  `docs: record the m4 checkpoint for the handover`)
- **Stack:** `task-34-authentication` (podman-compose,
  Netz `task-34-authentication_calc-net`)
- **Gesamtergebnis:** PASS (5/5)

Es wurden keine Passwort- oder Zertifikatswerte sowie keine
Response-Bodies protokolliert.

## 1. Operator-Endpoint ohne Client-Zertifikat

- **Befehl:**

  ```bash
  podman run --rm --network task-34-authentication_calc-net \
    -v "$PWD/secrets/step-ca/certs/root_ca.crt:/ca.crt:ro,Z" \
    docker.io/curlimages/curl:latest -sS -o /dev/null -w '%{http_code}\n' \
    --cacert /ca.crt https://operator-add:8082/actuator/health
  ```

- **Erwartung:** Ablehnung durch mTLS, TLS-Alert
  `certificate required`
- **HTTP-Code:** `000` (kein HTTP-Response; curl Exit 56,
  `tlsv13 alert certificate required`)
- **Ergebnis:** PASS

## 2. Discovery über localhost:8443 (mit CA-Zertifikat)

- **Befehl:**

  ```bash
  curl -sS -o /dev/null -w '%{http_code}\n' \
    --cacert secrets/step-ca/certs/root_ca.crt \
    https://localhost:8443/auth/v1/.well-known/openid-configuration
  ```

- **Erwartung:** HTTP `200`
- **HTTP-Code:** `200`
- **Ergebnis:** PASS

## 3. Login-Seite über localhost:8443 (mit CA-Zertifikat)

- **Befehl:**

  ```bash
  curl -sS -o /dev/null -w '%{http_code}\n' \
    --cacert secrets/step-ca/certs/root_ca.crt \
    https://localhost:8443/auth/v1/
  ```

- **Erwartung:** HTTP `200`
- **HTTP-Code:** `200`
- **Ergebnis:** PASS

## 4. /api/session ohne Session

- **Befehl:**

  ```bash
  curl -sS -o /dev/null -w '%{http_code}\n' \
    --cacert secrets/step-ca/certs/root_ca.crt \
    https://localhost:8443/api/session
  ```

- **Erwartung:** HTTP `401`
- **HTTP-Code:** `401`
- **Ergebnis:** PASS

## 5. GET /api/otlp-token ohne Session

- **Befehl:**

  ```bash
  curl -sS -o /dev/null -w '%{http_code}\n' \
    --cacert secrets/step-ca/certs/root_ca.crt \
    https://localhost:8443/api/otlp-token
  ```

- **Erwartung:** HTTP `401`
- **HTTP-Code:** `401`
- **Ergebnis:** PASS
