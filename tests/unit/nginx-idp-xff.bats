#!/usr/bin/env bats
# Proves that the IdP proxy (services/webui/idp-proxy.conf) overwrites a
# client-supplied X-Forwarded-For header with the real client address.
#
# nginx is the only entry point in front of the IdP, so Rauthy trusts the
# header nginx sets (trusted_proxies). A header echoed from the browser must
# never reach the IdP: appending it ($proxy_add_x_forwarded_for) would let a
# client spoof its address.
#
# The test runs the real idp-proxy.conf inside the built webui image against a
# local echo upstream. Two adaptations are made to the scratch copy only:
#   * proxy_pass points at the echo upstream instead of https://idp:8443,
#   * the proxy_ssl_* directives are dropped (no TLS upstream in the probe).
# The X-Forwarded-For / X-Real-IP directives under test stay untouched.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	SCRATCH="$WT_ROOT/tmp/nginx-idp-xff.$BATS_TEST_NUMBER"
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	mkdir -p "$SCRATCH/snippets"

	command -v podman >/dev/null 2>&1 || skip "podman is not available"
	podman image exists localhost/verteilter-taschenrechner_webui:latest \
		|| skip "the webui image is not built"

	# 9443 is the public listener, 8081 the echo upstream. nginx forwards the
	# /auth/ requests to the upstream, which answers with the headers it saw.
	cat >"$SCRATCH/nginx.conf" <<'EOF'
worker_processes 1;
pid /tmp/nginx.pid;
events { worker_connections 64; }
http {
	server {
		listen 9443;
		location /auth/ {
			include /etc/nginx/snippets/idp-proxy.conf;
		}
	}
	server {
		# IPv4 only on purpose: proxy_pass targets http://localhost:8081,
		# which falls back to 127.0.0.1 when ::1 is unavailable or refused.
		# A second `listen [::]:8081;` would abort nginx with
		# "socket() [::]:8081 failed (97: Address family not supported)"
		# in a container without IPv6, turning the whole suite red although
		# the proxy under test is correct.
		listen 8081;
		location / {
			return 200 "XFF=[$http_x_forwarded_for]\nREAL=[$http_x_real_ip]\nFWD=[$http_forwarded]\n";
		}
	}
}
EOF

	# Only the upstream is redirected and the TLS directives are dropped; the
	# proxy_set_header lines are copied verbatim from the real snippet.
	sed -e 's#proxy_pass https://idp:8443;#proxy_pass http://localhost:8081;#' \
		-e '/^proxy_ssl_/d' \
		"$WT_ROOT/services/webui/idp-proxy.conf" >"$SCRATCH/snippets/idp-proxy.conf"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# Sends a forged X-Forwarded-For / X-Real-IP plus any extra header given as an
# argument (e.g. "Forwarded: for=203.0.113.7") and prints the upstream view.
probe() {
	local extra=()
	while [ $# -gt 0 ]; do
		extra+=(-H "$1")
		shift
	done
	podman run --rm \
		--user 0 \
		-v "$SCRATCH/nginx.conf:/etc/nginx/nginx.conf:ro,z" \
		-v "$SCRATCH/snippets/idp-proxy.conf:/etc/nginx/snippets/idp-proxy.conf:ro,z" \
		--entrypoint sh localhost/verteilter-taschenrechner_webui:latest \
		-c '
			mkdir -p /tmp/client_body /tmp/proxy /tmp/fastcgi /tmp/uwsgi /tmp/scgi
			nginx || exit 1
			curl -sS --max-time 5 \
				-H "X-Forwarded-For: 203.0.113.7" \
				-H "X-Real-IP: 203.0.113.7" \
				"$@" \
				http://localhost:9443/auth/v1/pow
		' sh "${extra[@]}"
}

@test "the IdP proxy replaces a forged X-Forwarded-For with the real client address" {
	run probe
	[ "$status" -eq 0 ]
	printf '%s\n' "$output"

	xff="$(echo "$output" | sed -n 's/^XFF=\[\(.*\)\]$/\1/p')"
	real="$(echo "$output" | sed -n 's/^REAL=\[\(.*\)\]$/\1/p')"
	[ -n "$xff" ] && [ -n "$real" ] ||
		{ echo "the upstream echo returned no headers: $output" >&2; return 1; }

	# X-Forwarded-For and X-Real-IP both come from $remote_addr, so comparing
	# them with each other cannot fail. Assert one concrete client address
	# instead. curl connects to http://localhost:9443 inside the container,
	# so the address depends on the public listener: `listen 9443;` (IPv4
	# only) yields 127.0.0.1, a dual-stack listener may accept ::1 first.
	# Both are the real loopback client; a single concrete address is
	# required, so a chain or a forged value still fails.
	for header_value in "XFF=$xff" "REAL=$real"; do
		case "${header_value#*=}" in
			127.0.0.1|::1) ;;
			*)
				echo "${header_value%%=*} must be the real loopback client (127.0.0.1 or ::1): $header_value" >&2
				return 1
				;;
		esac
	done
	case "$xff" in
		*,*) echo "X-Forwarded-For must hold a single address, got: [$xff]" >&2; return 1 ;;
	esac

	# The client-supplied value must not be forwarded nor appended.
	if echo "$output" | grep -q '203.0.113.7'; then
		echo "the forged client address reached the IdP: $output" >&2
		return 1
	fi
}

@test "the IdP proxy drops a client-supplied Forwarded header" {
	run probe "Forwarded: for=203.0.113.7"
	[ "$status" -eq 0 ]
	printf '%s\n' "$output"

	echo "$output" | grep -q '^FWD=' ||
		{ echo "the upstream echo returned no Forwarded header line: $output" >&2; return 1; }
	fwd="$(echo "$output" | sed -n 's/^FWD=\[\(.*\)\]$/\1/p')"

	# RFC 7239 is a second way to carry the client address. The IdP must not
	# receive the forged value: the header is absent or empty upstream.
	# `nginx -t` would only validate that `proxy_set_header Forwarded "";`
	# parses, not that the header is dropped at runtime, so the echo upstream
	# above is the meaningful proof and the check stays runtime-only.
	if [ -n "$fwd" ]; then
		echo "the forged Forwarded header reached the IdP: FWD=[$fwd]" >&2
		return 1
	fi

	# The X-Forwarded-For overwrite of the first case must keep working.
	xff="$(echo "$output" | sed -n 's/^XFF=\[\(.*\)\]$/\1/p')"
	[ -n "$xff" ] ||
		{ echo "the upstream echo returned no X-Forwarded-For: $output" >&2; return 1; }
	if echo "$xff" | grep -q '203.0.113.7'; then
		echo "the forged client address reached the IdP via X-Forwarded-For: XFF=[$xff]" >&2
		return 1
	fi
}
