#!/usr/bin/env bats
# Guards the trusted-proxy configuration against drift (Review F3/F4 of
# TASK-73).
#
# Invariant: nginx in the webui container is the only TLS entry point and the
# only proxy in front of the IdP. Rauthy must trust exactly that proxy range,
# and the range is defined in exactly one place: TRUSTED_PROXIES in the idp
# service of podman-compose.yml (10.89.0.0/16, the rootless-podman pool).
#
# Precedence: per Rauthy docs, environment variables take precedence over
# values in rauthy.cfg. This test does not prove that precedence at runtime;
# it is taken "per Rauthy docs" and the test enforces its consequence: the
# value lives in the compose environment only, and rauthy.cfg carries no
# competing active value.
#
# Drift this test catches: a second TRUSTED_PROXIES definition (another
# service, a duplicated line), a changed prefix (/24 instead of /16), an
# active trusted_proxies in rauthy.cfg, or a second published host port that
# would make the IdP reachable past nginx.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	COMPOSE="$WT_ROOT/podman-compose.yml"
	RAUTHY_CFG="$WT_ROOT/config/idp/rauthy.cfg"
	[ -f "$COMPOSE" ] || fail "not found: $COMPOSE"
	[ -f "$RAUTHY_CFG" ] || fail "not found: $RAUTHY_CFG"
}

# service_block <name>: the lines of one service below `services:`.
service_block() {
	awk -v svc="$1" '
		$0 == "  " svc ":" { inside = 1; next }
		inside && /^  [A-Za-z0-9_-]+:$/ { exit }
		inside { print }
	' "$COMPOSE"
}

# Active TRUSTED_PROXIES definitions in the compose file, list or mapping
# syntax, comments ignored.
trusted_proxies_active() {
	grep -nE '^[[:space:]]*(-[[:space:]]+)?TRUSTED_PROXIES[[:space:]]*[:=]' "$1" || true
}

# Active trusted_proxies assignment in rauthy.cfg syntax (reads stdin),
# comments ignored.
cfg_trusted_proxies_active() {
	grep -E '^[[:space:]]*trusted_proxies[[:space:]]*=' || true
}

# Every list entry below a `ports:` key of a service block (reads stdin),
# one per line with the leading "- " removed. The entries are returned, not
# the key: a second mapping in the same list is drift too.
port_entries() {
	awk '
		/^[[:space:]]*ports:[[:space:]]*$/ { inside = 1; next }
		inside && /^[[:space:]]*-[[:space:]]*/ {
			line = $0
			sub(/^[[:space:]]*-[[:space:]]*/, "", line)
			print line
			next
		}
		inside { inside = 0 }
	'
}

@test "TRUSTED_PROXIES is defined exactly once, in the idp service, as 10.89.0.0/16" {
	block="$(service_block idp)"
	[ -n "$block" ] ||
		{ echo "the idp service block is empty" >&2; return 1; }
	echo "$block" | grep -q 'ghcr.io/sebadob/rauthy' ||
		{ echo "the extracted idp block is not the Rauthy service" >&2; return 1; }

	defs="$(trusted_proxies_active "$COMPOSE")"
	count="$(printf '%s\n' "$defs" | grep -c . || true)"
	[ "$count" -eq 1 ] ||
		{ echo "expected exactly one active TRUSTED_PROXIES definition, got $count:" >&2
		  printf '%s\n' "$defs" >&2; return 1; }

	# The single definition sits in the idp service ...
	echo "$block" | grep -qE '^[[:space:]]*(-[[:space:]]+)?TRUSTED_PROXIES[[:space:]]*[:=]' ||
		{ echo "TRUSTED_PROXIES is not defined in the idp service" >&2; return 1; }

	# ... and carries exactly the /16 pool range.
	value="$(printf '%s\n' "$defs" | sed -E 's/.*TRUSTED_PROXIES[[:space:]]*[:=][[:space:]]*//')"
	[ "$value" = "10.89.0.0/16" ] ||
		{ echo "TRUSTED_PROXIES drifted: expected 10.89.0.0/16, got [$value]" >&2; return 1; }
}

@test "rauthy.cfg carries no active trusted_proxies value" {
	# Positive control: the predicate really detects an active value, so the
	# empty result below is not vacuous.
	printf 'trusted_proxies = ["10.89.0.0/16"]\n' | cfg_trusted_proxies_active | grep -q . ||
		{ echo "the active-value predicate does not detect a drifted assignment" >&2; return 1; }

	active="$(cfg_trusted_proxies_active <"$RAUTHY_CFG")"
	[ -z "$active" ] ||
		{ echo "rauthy.cfg sets trusted_proxies although the compose environment is the single source:" >&2
		  printf '%s\n' "$active" >&2; return 1; }
}

@test "the webui is the only published network entry, the idp is not reachable directly" {
	keys="$(grep -nE '^[[:space:]]*ports:' "$COMPOSE" || true)"
	count="$(printf '%s\n' "$keys" | grep -c . || true)"
	[ "$count" -eq 1 ] ||
		{ echo "expected exactly one service with a ports key, got $count:" >&2
		  printf '%s\n' "$keys" >&2; return 1; }

	webui="$(service_block webui)"
	[ -n "$webui" ] ||
		{ echo "the webui service block is empty" >&2; return 1; }
	# All entries below ports:, not just the key: the published set must be
	# exactly the single nginx entry.
	entries="$(printf '%s\n' "$webui" | port_entries)"
	[ "$entries" = '"8443:8443"' ] ||
		{ echo "expected exactly the single published port \"8443:8443\" in webui, got:" >&2
		  printf '%s\n' "$entries" >&2; return 1; }

	idp="$(service_block idp)"
	if echo "$idp" | grep -qE '^[[:space:]]*ports:'; then
		echo "the idp publishes host ports and bypasses nginx" >&2
		return 1
	fi
	echo "$idp" | grep -qE '^[[:space:]]*expose:' ||
		{ echo "the idp has no expose block" >&2; return 1; }
}
