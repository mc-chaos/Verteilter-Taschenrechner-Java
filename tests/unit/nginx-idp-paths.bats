#!/usr/bin/env bats
# Proves that the nginx entry point blocks the IdP admin API from outside
# while it still proxies the OIDC login paths (services/webui/nginx.conf).
#
# The test runs the real nginx.conf inside the built webui image. Two
# adaptations are made to the scratch copy only:
#   * the listen port moves from 8443 to 9443, so the IdP upstream
#     (127.0.0.1:8443) cannot loop back into this nginx instance;
#   * throwaway self-signed certificates stand in for the step-ca material.
# Every upstream is unreachable. A path that nginx proxies therefore answers
# 502 (bad gateway), while a blocked path answers 403 or 404 from nginx
# itself: the status code distinguishes "forwarded" from "blocked" without a
# running IdP.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	SCRATCH="$WT_ROOT/tmp/nginx-idp-paths.$BATS_TEST_NUMBER"
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	mkdir -p "$SCRATCH/snippets"

	# The throwaway key lives only under the gitignored tmp/ scratch path and
	# is created with mode 0600; it never enters the repository.
	KEY_FILE="$SCRATCH/tls.key"

	command -v podman >/dev/null 2>&1 || skip "podman is not available"
	podman image exists localhost/verteilter-taschenrechner_webui:latest \
		|| skip "the webui image is not built"
	command -v openssl >/dev/null 2>&1 || skip "openssl is not available"

	openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
		-addext "subjectAltName=DNS:localhost,IP:127.0.0.1" \
		-keyout "$KEY_FILE" -out "$SCRATCH/tls.crt" >/dev/null 2>&1
	chmod 0600 "$KEY_FILE"
	cp "$SCRATCH/tls.crt" "$SCRATCH/root_ca.crt"
	sed -e 's/listen 8443 ssl;/listen 9443 ssl;/' \
		-e 's#pid /run/nginx.pid;#pid /tmp/nginx.pid;#' \
		"$WT_ROOT/services/webui/nginx.conf" >"$SCRATCH/nginx.conf"
	cp "$WT_ROOT/services/webui/idp-proxy.conf" "$SCRATCH/snippets/idp-proxy.conf"
	cp "$WT_ROOT/services/webui/frontend-proxy.conf" "$SCRATCH/snippets/frontend-proxy.conf"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# Prints one "<path> <status>" line per path.
probe() {
	podman run --rm \
		--user 0 \
		--add-host frontend:127.0.0.1 \
		--add-host idp:127.0.0.1 \
		--add-host otel-collector:127.0.0.1 \
		-v "$SCRATCH/nginx.conf:/etc/nginx/nginx.conf:ro,z" \
		-v "$SCRATCH/snippets/idp-proxy.conf:/etc/nginx/snippets/idp-proxy.conf:ro,z" \
		-v "$SCRATCH/snippets/frontend-proxy.conf:/etc/nginx/snippets/frontend-proxy.conf:ro,z" \
		-v "$SCRATCH/tls.crt:/run/nginx-tls/tls.crt:ro,z" \
		-v "$KEY_FILE:/run/nginx-tls/tls.key:ro,z" \
		-v "$SCRATCH/root_ca.crt:/run/secrets/stepca-root.crt:ro,z" \
		--entrypoint sh localhost/verteilter-taschenrechner_webui:latest \
		-c '
			mkdir -p /tmp/client_body /tmp/proxy /tmp/fastcgi /tmp/uwsgi /tmp/scgi
			nginx || exit 1
			for p in "$@"; do
				code="$(curl -sS --cacert /run/nginx-tls/tls.crt -o /dev/null \
					-w "%{http_code}" --max-time 5 "https://localhost:9443$p")"
				printf "%s %s\n" "$p" "$code"
			done
		' probe "$@"
}

@test "IdP admin API is blocked while the OIDC login paths stay open" {
	run probe \
		/auth/v1/.well-known/openid-configuration \
		/auth/v1/pow \
		/auth/v1/oidc/authorize \
		/auth/v1/oidc/token \
		/auth/v1/oidc/certs \
		/auth/v1/oidc/userinfo \
		/auth/v1/oidc/logout \
		/auth/v1/ \
		/auth/v1/_app/chunks/app.js \
		/auth/v1/theme/style.css \
		/auth/v1/admin \
		/auth/v1/users \
		/auth/v1/users/someone \
		/auth/v1/clients \
		/auth/v1/roles \
		/auth/v1/groups \
		/auth/v1/scopes \
		/auth/v1/sessions \
		/auth/v1/api_keys \
		/auth/v1/blacklist \
		/auth/v1/events \
		/auth/v1/encryption \
		/auth/v1/webauthn \
		/auth/v1/health \
		/auth/v1/not-exposed

	[ "$status" -eq 0 ]
	printf '%s\n' "$output"

	# Proxied: 502 because the IdP upstream is not running in this probe.
	for path in \
		/auth/v1/.well-known/openid-configuration \
		/auth/v1/pow \
		/auth/v1/oidc/authorize \
		/auth/v1/oidc/token \
		/auth/v1/oidc/certs \
		/auth/v1/oidc/userinfo \
		/auth/v1/oidc/logout \
		/auth/v1/ \
		/auth/v1/_app/chunks/app.js \
		/auth/v1/theme/style.css; do
		echo "$output" | grep -qx "$path 502" ||
			{ printf '%s\n' "$path must be proxied to the IdP (expected 502), got: $(echo "$output" | grep "^$path ")" >&2; return 1; }
	done

	# Blocked with an explicit 403.
	for path in \
		/auth/v1/users \
		/auth/v1/users/someone \
		/auth/v1/clients \
		/auth/v1/roles \
		/auth/v1/groups \
		/auth/v1/scopes \
		/auth/v1/sessions \
		/auth/v1/api_keys \
		/auth/v1/blacklist \
		/auth/v1/events \
		/auth/v1/encryption \
		/auth/v1/webauthn \
		/auth/v1/health; do
		echo "$output" | grep -qx "$path 403" ||
			{ printf '%s\n' "$path must be answered with 403, got: $(echo "$output" | grep "^$path ")" >&2; return 1; }
	done

	# Everything else below /auth/ is not exposed: 404, not proxied.
	for path in /auth/v1/admin /auth/v1/not-exposed; do
		echo "$output" | grep -qx "$path 404" ||
			{ printf '%s\n' "$path must be answered with 404, got: $(echo "$output" | grep "^$path ")" >&2; return 1; }
	done
}
