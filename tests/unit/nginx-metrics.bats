#!/usr/bin/env bats
# Proves that nginx exposes its performance counters through stub_status on an
# internal endpoint, that the public 8443 entry point does not expose them, and
# that services/webui documents the endpoint and its purpose (TASK-40.8).
#
# The public entry point is the only published port (podman-compose.yml,
# `ports: 8443:8443`). An endpoint on any other listener is therefore internal
# to calc-net. The test runs the real nginx.conf inside the built webui image;
# like nginx-idp-paths.bats it moves the public listener to 9443 and uses
# throwaway certificates in a scratch copy only.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	CONF="$WT_ROOT/services/webui/nginx.conf"
	SCRATCH="$WT_ROOT/tmp/nginx-metrics.$BATS_TEST_NUMBER"
	if [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
	mkdir -p "$SCRATCH"
}

teardown() {
	if [ -n "${SCRATCH:-}" ] && [ -d "$SCRATCH" ]; then
		find "$SCRATCH" -depth -delete
	fi
}

# Extracts the listen specification and location of every server/location
# that carries stub_status, one "<listen>\t<location>" line per listen.
# A server without an explicit listen defaults to port 80.
stub_entries() {
	python3 - "$1" <<'PY'
import re
import sys

src = open(sys.argv[1]).read()
# Comments may contain braces or the word stub_status.
src = re.sub(r'#[^\n]*', '', src)


def iter_blocks(text, keyword):
    for match in re.finditer(r'\b' + keyword + r'\b([^{;]*)\{', text):
        start = match.end() - 1
        depth = 0
        index = start
        while index < len(text):
            char = text[index]
            if char == '{':
                depth += 1
            elif char == '}':
                depth -= 1
                if depth == 0:
                    break
            index += 1
        yield match.group(1).strip(), text[start + 1:index]


stub = re.compile(r'\bstub_status\s*;')
for _server_arg, server_body in iter_blocks(src, 'server'):
    listens = re.findall(r'\blisten\s+([^;]+);', server_body) or ['80']
    entries = []
    for location_arg, location_body in iter_blocks(server_body, 'location'):
        if stub.search(location_body):
            entries.append(location_arg)
    if not entries and stub.search(server_body):
        entries.append('')
    for location_arg in entries:
        for listen in listens:
            print(f"{listen.strip()}\t{location_arg}")
PY
}

# Prints the port of one listen specification, e.g. "8443 ssl" -> 8443,
# "127.0.0.1:8080" -> 8080 or "[::]:8080" -> 8080.
listen_port() {
	local spec="$1" port
	spec="${spec%% *}" # drop flags such as ssl or default_server
	case "$spec" in
		*:*) port="${spec##*:}" ;;
		*) port="$spec" ;;
	esac
	[[ "$port" =~ ^[0-9]+$ ]] && printf '%s' "$port"
}

# Turns a location specification into a request path, e.g.
# "= /stub_status" -> /stub_status and "^~ /metrics" -> /metrics.
location_path() {
	local spec="$1"
	spec="${spec#= }"
	spec="${spec#^~ }"
	spec="${spec#~* }"
	spec="${spec#~ }"
	spec="${spec#^}"
	# shellcheck disable=SC2086 # intentional: split the spec into words, only the first is used
	set -- $spec
	printf '%s' "${1:-/}"
}

@test "stub_status is exposed only on an internal listener, not the public 8443 entry point" {
	command -v podman >/dev/null 2>&1 || skip "podman is not available"
	podman image exists localhost/verteilter-taschenrechner_webui:latest ||
		skip "the webui image is not built"
	command -v openssl >/dev/null 2>&1 || skip "openssl is not available"

	mapfile -t entries < <(stub_entries "$CONF")
	[ "${#entries[@]}" -gt 0 ] ||
		{ echo "nginx.conf configures no stub_status endpoint" >&2; return 1; }

	internal_port=""
	internal_path=""
	for entry in "${entries[@]}"; do
		listens="${entry%%$'\t'*}"
		location="${entry#*$'\t'}"
		IFS=',' read -ra specs <<<"$listens"
		for spec in "${specs[@]}"; do
			port="$(listen_port "$spec")"
			[ -n "$port" ] ||
				{ echo "cannot determine a port from listen '$spec'" >&2; return 1; }
			if [ "$port" = "8443" ]; then
				echo "stub_status is reachable on the public 8443 entry point (location '${location:-server}')" >&2
				return 1
			fi
			[ -n "$internal_port" ] || internal_port="$port"
			[ -n "$internal_path" ] || internal_path="$(location_path "$location")"
		done
	done
	[ -n "$internal_port" ] ||
		{ echo "stub_status has no internal listener" >&2; return 1; }

	printf 'internal endpoint: http://localhost:%s%s\n' "$internal_port" "$internal_path"

	# Scratch copy of the real configuration: public listener on 9443 so the
	# IdP upstream cannot loop back, throwaway certificates for the TLS key
	# material, pid on the writable /tmp.
	mkdir -p "$SCRATCH/snippets"
	key_file="$SCRATCH/tls.key"
	openssl req -x509 -newkey rsa:2048 -nodes -days 1 -subj /CN=localhost \
		-addext "subjectAltName=DNS:localhost,IP:127.0.0.1" \
		-keyout "$key_file" -out "$SCRATCH/tls.crt" >/dev/null 2>&1
	chmod 0600 "$key_file"
	cp "$SCRATCH/tls.crt" "$SCRATCH/root_ca.crt"
	sed -e 's/listen 8443 ssl;/listen 9443 ssl;/g' \
		-e 's#pid /run/nginx.pid;#pid /tmp/nginx.pid;#' \
		"$CONF" >"$SCRATCH/nginx.conf"
	cp "$WT_ROOT/services/webui/idp-proxy.conf" "$SCRATCH/snippets/idp-proxy.conf"
	cp "$WT_ROOT/services/webui/frontend-proxy.conf" "$SCRATCH/snippets/frontend-proxy.conf"

	# The internal endpoint answers with the stub_status counters.
	run podman run --rm \
		--user 0 \
		--add-host frontend:127.0.0.1 \
		--add-host idp:127.0.0.1 \
		--add-host otel-collector:127.0.0.1 \
		-v "$SCRATCH/nginx.conf:/etc/nginx/nginx.conf:ro,z" \
		-v "$SCRATCH/snippets/idp-proxy.conf:/etc/nginx/snippets/idp-proxy.conf:ro,z" \
		-v "$SCRATCH/snippets/frontend-proxy.conf:/etc/nginx/snippets/frontend-proxy.conf:ro,z" \
		-v "$SCRATCH/tls.crt:/run/nginx-tls/tls.crt:ro,z" \
		-v "$key_file:/run/nginx-tls/tls.key:ro,z" \
		-v "$SCRATCH/root_ca.crt:/run/secrets/stepca-root.crt:ro,z" \
		--entrypoint sh localhost/verteilter-taschenrechner_webui:latest \
		-c '
			mkdir -p /tmp/client_body /tmp/proxy /tmp/fastcgi /tmp/uwsgi /tmp/scgi
			nginx -t || exit 1
			nginx || exit 1
			curl -sS -o /tmp/body -w "STATUS=%{http_code}\n" \
				--max-time 5 "http://localhost:$1$2"
			cat /tmp/body
		' probe "$internal_port" "$internal_path"
	[ "$status" -eq 0 ] ||
		{ printf '%s\n' "$output" >&2; return 1; }
	printf '%s\n' "$output"
	echo "$output" | grep -q '^STATUS=200$' ||
		{ echo "the internal endpoint did not answer 200" >&2; return 1; }
	echo "$output" | grep -q 'Active connections:' ||
		{ echo "the internal endpoint served no stub_status counters" >&2; return 1; }

	# The public entry point serves no counters under the same path.
	run podman run --rm \
		--user 0 \
		--add-host frontend:127.0.0.1 \
		--add-host idp:127.0.0.1 \
		--add-host otel-collector:127.0.0.1 \
		-v "$SCRATCH/nginx.conf:/etc/nginx/nginx.conf:ro,z" \
		-v "$SCRATCH/snippets/idp-proxy.conf:/etc/nginx/snippets/idp-proxy.conf:ro,z" \
		-v "$SCRATCH/snippets/frontend-proxy.conf:/etc/nginx/snippets/frontend-proxy.conf:ro,z" \
		-v "$SCRATCH/tls.crt:/run/nginx-tls/tls.crt:ro,z" \
		-v "$key_file:/run/nginx-tls/tls.key:ro,z" \
		-v "$SCRATCH/root_ca.crt:/run/secrets/stepca-root.crt:ro,z" \
		--entrypoint sh localhost/verteilter-taschenrechner_webui:latest \
		-c '
			mkdir -p /tmp/client_body /tmp/proxy /tmp/fastcgi /tmp/uwsgi /tmp/scgi
			nginx || exit 1
			curl -sS --cacert /run/nginx-tls/tls.crt -o /tmp/body \
				-w "STATUS=%{http_code}\n" --max-time 5 \
				"https://localhost:9443$1"
			cat /tmp/body
		' probe "$internal_path"
	[ "$status" -eq 0 ] ||
		{ printf '%s\n' "$output" >&2; return 1; }
	printf '%s\n' "$output"
	if echo "$output" | grep -q 'Active connections:'; then
		echo "the public 8443 entry point exposes the nginx counters" >&2
		return 1
	fi
}

@test "services/webui documents the stub_status endpoint and its purpose" {
	docs="$(find "$WT_ROOT/services/webui" -type f -name '*.md' | sort)"
	[ -n "$docs" ] ||
		{ echo "no markdown documentation under services/webui" >&2; return 1; }

	# shellcheck disable=SC2086 # intentional splitting into file arguments
	grep -qi 'stub_status' $docs ||
		{ echo "the documentation does not name stub_status" >&2; return 1; }
	# shellcheck disable=SC2086
	grep -qE '/[A-Za-z0-9_.-]+' $docs ||
		{ echo "the documentation names no endpoint path" >&2; return 1; }
	# shellcheck disable=SC2086
	grep -qiE 'collector|scrape|metrics|performance|counters' $docs ||
		{ echo "the documentation does not explain the endpoint's purpose" >&2; return 1; }
}
