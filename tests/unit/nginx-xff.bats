#!/usr/bin/env bats
# Proves that the nginx entry point overwrites a client-supplied
# X-Forwarded-For header with the real peer address for the /api/ and /otlp/
# locations (services/webui/nginx.conf and frontend-proxy.conf).
#
# nginx is the only entry point in front of the frontend (BFF) and the OTLP
# collector. Both consume the client address from X-Forwarded-For, so the
# header must never be passed through or appended: `$proxy_add_x_forwarded_for`
# would keep a forged address as the leftmost (client) entry.
#
# Two layers:
#   * a static check of the effective location configuration (runtime free),
#   * a runtime probe that runs the real nginx.conf inside the built webui
#     image against echo upstreams and sends a forged X-Forwarded-For.
#
# Runtime adaptations are made to the scratch copy only:
#   * the public listener moves from 8443 to 9443,
#   * frontend-proxy.conf points at a local echo upstream and its
#     proxy_ssl_* directives are dropped (no TLS upstream in the probe),
#   * two echo servers answer on 8081 (frontend) and 4318 (collector).
# The proxy_set_header directives under test stay untouched.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	SCRATCH="$WT_ROOT/tmp/nginx-xff.$BATS_TEST_NUMBER"
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	mkdir -p "$SCRATCH/snippets"

	command -v podman >/dev/null 2>&1 || skip "podman is not available"
	podman image exists localhost/verteilter-taschenrechner_webui:latest \
		|| skip "the webui image is not built"
	command -v openssl >/dev/null 2>&1 || skip "openssl is not available"

	KEY_FILE="$SCRATCH/tls.key"
	openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
		-addext "subjectAltName=DNS:localhost,IP:127.0.0.1" \
		-keyout "$KEY_FILE" -out "$SCRATCH/tls.crt" >/dev/null 2>&1
	chmod 0600 "$KEY_FILE"

	# frontend-proxy.conf: only the upstream and the TLS lines are adapted.
	sed -e 's#proxy_pass https://frontend:8080;#proxy_pass http://frontend:8082;#' \
		-e '/^proxy_ssl_/d' \
		"$WT_ROOT/services/webui/frontend-proxy.conf" >"$SCRATCH/snippets/frontend-proxy.conf"
	cp "$WT_ROOT/services/webui/idp-proxy.conf" "$SCRATCH/snippets/idp-proxy.conf"

	# The real nginx.conf with the public listener moved and two echo
	# upstreams appended inside the http block. The echo answers with the
	# X-Forwarded-For value it actually received.
	sed -e 's/listen 8443 ssl;/listen 9443 ssl;/' \
		-e 's#pid /run/nginx.pid;#pid /tmp/nginx.pid;#' \
		"$WT_ROOT/services/webui/nginx.conf" >"$SCRATCH/nginx.full"
	sed '$d' "$SCRATCH/nginx.full" >"$SCRATCH/nginx.conf"
	cat >>"$SCRATCH/nginx.conf" <<'EOF'
  server {
    listen 8082;
    location / { return 200 "XFF=[$http_x_forwarded_for]\n"; }
  }
  server {
    listen 4318;
    location / { return 200 "XFF=[$http_x_forwarded_for]\n"; }
  }
}
EOF
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# Prints the effective X-Forwarded-For configuration of a location, following
# include lines into services/webui/*.conf:
#   XFF=<value>          one line per proxy_set_header X-Forwarded-For
#   FORBIDDEN=<line>     a pass-through or append form
#   MISSING-LOCATION     the location does not exist
effective_xff() {
	python3 - "$WT_ROOT" "$1" <<'PY'
import re
import sys
from pathlib import Path

root = Path(sys.argv[1])
wanted = sys.argv[2]
text = (root / "services/webui/nginx.conf").read_text()
text = re.sub(r"#[^\n]*", "", text)


def blocks(src, keyword):
    for match in re.finditer(r"\b" + keyword + r"\b([^{;]*)\{", src):
        start = match.end() - 1
        depth = 0
        for index in range(start, len(src)):
            char = src[index]
            if char == "{":
                depth += 1
            elif char == "}":
                depth -= 1
                if depth == 0:
                    yield match.group(1).strip(), src[start + 1:index]
                    break


def expand(body):
    out = []
    for line in body.splitlines():
        match = re.match(r"\s*include\s+([^;]+);", line)
        if match:
            target = match.group(1).strip()
            if target.startswith("/etc/nginx/snippets/"):
                snippet = root / "services/webui" / target.rsplit("/", 1)[1]
                if snippet.exists():
                    out.extend(expand(re.sub(r"#[^\n]*", "", snippet.read_text())))
                    continue
        out.append(line)
    return out


body = None
for arg, candidate in blocks(text, "location"):
    if arg == wanted:
        body = candidate
        break
if body is None:
    print("MISSING-LOCATION")
    sys.exit(0)

for line in expand(body):
    stripped = line.strip()
    if re.search(r"proxy_set_header\s+X-Forwarded-For\b", stripped):
        print("XFF=" + stripped.split("X-Forwarded-For", 1)[1].strip().rstrip(";").strip())
    if "$proxy_add_x_forwarded_for" in stripped or "$http_x_forwarded_for" in stripped:
        print("FORBIDDEN=" + stripped)
PY
}

# Sends a forged X-Forwarded-For to the given nginx paths and prints
# "<path> XFF=[<value the upstream saw>]" per path.
probe() {
	podman run --rm \
		--user 0 \
		--add-host frontend:127.0.0.1 \
		--add-host otel-collector:127.0.0.1 \
		--add-host idp:127.0.0.1 \
		-v "$SCRATCH/nginx.conf:/etc/nginx/nginx.conf:ro,z" \
		-v "$SCRATCH/snippets/frontend-proxy.conf:/etc/nginx/snippets/frontend-proxy.conf:ro,z" \
		-v "$SCRATCH/snippets/idp-proxy.conf:/etc/nginx/snippets/idp-proxy.conf:ro,z" \
		-v "$SCRATCH/tls.crt:/run/nginx-tls/tls.crt:ro,z" \
		-v "$KEY_FILE:/run/nginx-tls/tls.key:ro,z" \
		-v "$SCRATCH/tls.crt:/run/secrets/stepca-root.crt:ro,z" \
		--entrypoint sh localhost/verteilter-taschenrechner_webui:latest \
		-c '
			mkdir -p /tmp/client_body /tmp/proxy /tmp/fastcgi /tmp/uwsgi /tmp/scgi
			nginx || exit 1
			for p in "$@"; do
				body="$(curl -sS --cacert /run/nginx-tls/tls.crt --max-time 5 \
					-H "X-Forwarded-For: 203.0.113.7" \
					"https://localhost:9443$p")"
				printf "%s %s\n" "$p" "$body"
			done
		' probe "$@"
}

# Asserts that the forged address neither reached the upstream nor became a
# chain, and that the upstream saw exactly one real loopback client.
assert_overwritten() {
	local path="$1" xff
	xff="$(printf '%s\n' "$output" |
		sed -n "s#^$(printf '%s' "$path" | sed 's/[.[\*^$]/\\&/g') XFF=\[\(.*\)\]\$#\1#p")"
	[ -n "$xff" ] ||
		{ echo "the upstream echo returned no X-Forwarded-For for $path: $output" >&2; return 1; }
	if printf '%s' "$xff" | grep -q '203\.0\.113\.7'; then
		echo "the forged client address reached the upstream for $path: [$xff]" >&2
		return 1
	fi
	case "$xff" in
		127.0.0.1|::1) ;;
		*)
			echo "$path must see the real loopback client (127.0.0.1 or ::1), got: [$xff]" >&2
			return 1
			;;
	esac
}

# --- static check -----------------------------------------------------------

@test "/api/ sets X-Forwarded-For to the real client address" {
	run effective_xff /api/
	[ "$status" -eq 0 ]
	printf '%s\n' "$output"

	[ "$(printf '%s\n' "$output" | grep -c '^XFF=' || true)" -eq 1 ] ||
		{ echo "expected exactly one X-Forwarded-For directive for /api/" >&2; return 1; }
	[ "$(printf '%s\n' "$output" | sed -n 's/^XFF=//p')" = "\$remote_addr" ] ||
		{ echo "/api/ must set X-Forwarded-For to \$remote_addr" >&2; return 1; }
	! printf '%s\n' "$output" | grep -q '^FORBIDDEN=' ||
		{ echo "/api/ passes through or appends a client-supplied address" >&2; return 1; }
}

@test "/otlp/ sets X-Forwarded-For to the real client address" {
	run effective_xff /otlp/
	[ "$status" -eq 0 ]
	printf '%s\n' "$output"

	[ "$(printf '%s\n' "$output" | grep -c '^XFF=' || true)" -eq 1 ] ||
		{ echo "expected exactly one X-Forwarded-For directive for /otlp/" >&2; return 1; }
	[ "$(printf '%s\n' "$output" | sed -n 's/^XFF=//p')" = "\$remote_addr" ] ||
		{ echo "/otlp/ must set X-Forwarded-For to \$remote_addr" >&2; return 1; }
	! printf '%s\n' "$output" | grep -q '^FORBIDDEN=' ||
		{ echo "/otlp/ passes through or appends a client-supplied address" >&2; return 1; }
}

# --- runtime spoofing proof --------------------------------------------------

@test "a forged X-Forwarded-For is overwritten towards the frontend and the collector" {
	local rc=0
	run probe /api/ping /otlp/v1/traces
	printf '%s\n' "$output"
	[ "$status" -eq 0 ] || rc=1

	assert_overwritten /api/ping || rc=1
	assert_overwritten /otlp/v1/traces || rc=1
	return "$rc"
}
