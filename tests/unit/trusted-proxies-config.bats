#!/usr/bin/env bats
# Guards the trusted-proxy configuration against drift (Review F3/F4 of
# TASK-73, hardened for F2-F4 of TASK-91).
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
# The compose facts are read through trusted_proxies_probe.py, a real YAML
# parser (python3 + PyYAML), and rauthy.cfg through the same helper's TOML
# parser (tomllib), not by grepping the text. Quoted keys or values,
# inline comments, the mapping form of `environment` with a list value and
# YAML merge keys therefore resolve to the same fact instead of being
# reported as drift (F2). The service `network_mode` is checked as well, so
# `network_mode: host` on the idp cannot silently bypass nginx (F3).
#
# COMPOSE_FILE, override files and auto-loaded base files are in scope
# (F1/F2 of TASK-115): the stack entry point scripts/compose-up.sh pins
# `-f podman-compose.yml`, and the last test rejects every other file that
# podman compose would merge next to it - the override names, the
# auto-loaded base names (compose.yaml, compose.yml, docker-compose.yml,
# docker-compose.yaml), a second -f in the script and COMPOSE_FILE - so the
# drift check cannot be bypassed unnoticed.
#
# Drift this test catches: a second TRUSTED_PROXIES definition (another
# service, a duplicated line), a changed prefix (/24 instead of /16), an
# active trusted_proxies in rauthy.cfg, a second published host port, or a
# network mode that makes the IdP reachable past nginx.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	COMPOSE="$WT_ROOT/podman-compose.yml"
	RAUTHY_CFG="$WT_ROOT/config/idp/rauthy.cfg"
	PROBE="$BATS_TEST_DIRNAME/trusted_proxies_probe.py"
	[ -f "$COMPOSE" ] || fail "not found: $COMPOSE"
	[ -f "$RAUTHY_CFG" ] || fail "not found: $RAUTHY_CFG"
	[ -f "$PROBE" ] || fail "not found: $PROBE"
	command -v python3 >/dev/null 2>&1 || fail "python3 is required"
	python3 -c 'import yaml' 2>/dev/null ||
		fail "python3 with PyYAML is required (pip install pyyaml)"
}

# probe <command> <file> [args]: ask the YAML-aware helper for a fact.
probe() {
	python3 "$PROBE" "$@"
}

# Active TRUSTED_PROXIES definitions in the compose file, one
# `service<TAB>value` line per definition, whatever the YAML spelling.
trusted_proxies_active() {
	probe env-all "$1" TRUSTED_PROXIES
}

# Active trusted_proxies assignments in rauthy.cfg, one
# `dotted.path<TAB>value` line per definition. The file is parsed as TOML
# (tomllib), so a section, a dotted key, a quoted key, whitespace or an
# inline comment resolve to the same fact and a commented-out assignment is
# not a definition (F3 of TASK-105).
cfg_trusted_proxies_active() {
	probe cfg-all "$1" trusted_proxies
}

# cfg_case <label> <expected> <document>: write the TOML document to a
# per-case file and require exactly the expected `path<TAB>value` lines.
cfg_case() {
	local label="$1" expected="$2" document="$3" got file
	file="$BATS_TEST_TMPDIR/$(printf '%s' "$label" | tr -cs '[:alnum:]' '_').cfg"
	printf '%s\n' "$document" >"$file"
	got="$(cfg_trusted_proxies_active "$file")"
	[ "$got" = "$expected" ] ||
		{ echo "$label: expected [$expected], got [$got]" >&2; return 1; }
}

# check_form <label> <compose document>: the document defines TRUSTED_PROXIES
# once, on the idp service, as 10.89.0.0/16 - an equivalent spelling must not
# be reported as drift.
check_form() {
	local label="$1" document="$2" got expected
	printf '%s\n' "$document" >"$BATS_TEST_TMPDIR/form.yml"
	got="$(probe env-all "$BATS_TEST_TMPDIR/form.yml" TRUSTED_PROXIES)"
	expected="$(printf 'idp\t10.89.0.0/16')"
	[ "$got" = "$expected" ] ||
		{ echo "$label: expected [$expected], got [$got]" >&2; return 1; }
}

@test "TRUSTED_PROXIES is defined exactly once, in the idp service, as 10.89.0.0/16" {
	image="$(probe image "$COMPOSE" idp)"
	case "$image" in
		ghcr.io/sebadob/rauthy*) ;;
		*) { echo "the idp service is not the Rauthy service: image [$image]" >&2; return 1; } ;;
	esac

	defs="$(trusted_proxies_active "$COMPOSE")"
	count="$(printf '%s\n' "$defs" | grep -c . || true)"
	[ "$count" -eq 1 ] ||
		{ echo "expected exactly one active TRUSTED_PROXIES definition, got $count:" >&2
		  printf '%s\n' "$defs" >&2; return 1; }

	# The single definition sits in the idp service ...
	service="$(printf '%s\n' "$defs" | cut -f1)"
	[ "$service" = "idp" ] ||
		{ echo "TRUSTED_PROXIES is defined in [$service], not in the idp service" >&2; return 1; }

	# ... and carries exactly the /16 pool range.
	value="$(printf '%s\n' "$defs" | cut -f2)"
	[ "$value" = "10.89.0.0/16" ] ||
		{ echo "TRUSTED_PROXIES drifted: expected 10.89.0.0/16, got [$value]" >&2; return 1; }
}

@test "equivalent YAML spellings of TRUSTED_PROXIES are not reported as drift" {
	check_form "list item" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      - TRUSTED_PROXIES=10.89.0.0/16'

	check_form "mapping scalar" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      TRUSTED_PROXIES: 10.89.0.0/16'

	check_form "quoted key and value" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      "TRUSTED_PROXIES": "10.89.0.0/16"'

	check_form "inline comment" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      TRUSTED_PROXIES: 10.89.0.0/16  # rootless podman pool'

	check_form "mapping with flow list value" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      TRUSTED_PROXIES: [10.89.0.0/16]'

	check_form "mapping with block list value" 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      TRUSTED_PROXIES:
        - 10.89.0.0/16'

	check_form "YAML merge key" 'x-idp-env: &idp-env
  TRUSTED_PROXIES: 10.89.0.0/16
services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      <<: *idp-env'

	# The parser is not merely permissive: a drifted prefix is still seen ...
	printf '%s\n' 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      "TRUSTED_PROXIES": "10.89.0.0/24"' >"$BATS_TEST_TMPDIR/drift.yml"
	got="$(probe env-all "$BATS_TEST_TMPDIR/drift.yml" TRUSTED_PROXIES)"
	[ "$got" = "$(printf 'idp\t10.89.0.0/24')" ] ||
		{ echo "a /24 drift was not extracted, got [$got]" >&2; return 1; }

	# ... and a second definition is still counted, even under a quoted key.
	printf '%s\n' 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    environment:
      TRUSTED_PROXIES: 10.89.0.0/16
  backend:
    image: example/backend
    environment:
      "TRUSTED_PROXIES": 10.89.0.0/16' >"$BATS_TEST_TMPDIR/duplicate.yml"
	count="$(probe env-all "$BATS_TEST_TMPDIR/duplicate.yml" TRUSTED_PROXIES | grep -c . || true)"
	[ "$count" -eq 2 ] ||
		{ echo "a duplicate definition was not counted, got $count" >&2; return 1; }
}

@test "the rauthy.cfg parser detects an active trusted_proxies in every TOML spelling" {
	# A definition is detected whatever its path or spelling: top level,
	# inside a section, as a dotted key, with a quoted key, with surrounding
	# whitespace and an inline comment, as a scalar, and under the uppercase
	# environment alias.
	cfg_case "top-level array" \
		"$(printf 'trusted_proxies\t10.89.0.0/16')" \
		'trusted_proxies = ["10.89.0.0/16"]'
	cfg_case "section" \
		"$(printf 'server.trusted_proxies\t10.89.0.0/16')" \
		'[server]
trusted_proxies = ["10.89.0.0/16"]'
	cfg_case "dotted key" \
		"$(printf 'server.trusted_proxies\t10.89.0.0/16')" \
		'server.trusted_proxies = ["10.89.0.0/16"]'
	cfg_case "quoted key whitespace inline comment" \
		"$(printf 'server.trusted_proxies\t10.89.0.0/16')" \
		'[server]
  "trusted_proxies"   =   ["10.89.0.0/16"]   # rootless podman pool'
	cfg_case "single-quoted scalar" \
		"$(printf 'server.trusted_proxies\t10.89.0.0/16')" \
		"[server]
trusted_proxies = '10.89.0.0/16'"
	cfg_case "uppercase env alias" \
		"$(printf 'TRUSTED_PROXIES\t10.89.0.0/16')" \
		'TRUSTED_PROXIES = ["10.89.0.0/16"]'
}

@test "the rauthy.cfg parser ignores comments and lookalike keys" {
	# The parser is not merely permissive: a commented-out assignment is not
	# a definition ...
	cfg_case "commented out" "" \
		'# trusted_proxies = ["10.89.0.0/16"]'
	# ... and a longer key is not the trusted_proxies key.
	cfg_case "lookalike key" "" \
		'[server]
trusted_proxies_extra = ["10.89.0.0/16"]'
}

@test "rauthy.cfg carries no active trusted_proxies value" {
	# Positive control: the predicate really detects an active value, so the
	# empty result below is not vacuous.
	cfg_case "positive control" \
		"$(printf 'server.trusted_proxies\t10.89.0.0/16')" \
		'[server]
trusted_proxies = ["10.89.0.0/16"]'

	active="$(cfg_trusted_proxies_active "$RAUTHY_CFG")"
	[ -z "$active" ] ||
		{ echo "rauthy.cfg sets trusted_proxies although the compose environment is the single source:" >&2
		  printf '%s\n' "$active" >&2; return 1; }
}

@test "the webui is the only published network entry, the idp is not reachable directly" {
	published="$(probe ports "$COMPOSE")"
	services_with_ports="$(printf '%s\n' "$published" | cut -f1 | sort -u | grep -c . || true)"
	[ "$services_with_ports" -eq 1 ] ||
		{ echo "expected exactly one service with published ports, got $services_with_ports:" >&2
		  printf '%s\n' "$published" >&2; return 1; }

	# All entries below ports:, not just the key: the published set must be
	# exactly the single nginx entry.
	webui="$(probe ports "$COMPOSE" webui | cut -f2)"
	[ "$webui" = "8443:8443" ] ||
		{ echo "expected exactly the single published port 8443:8443 in webui, got:" >&2
		  printf '%s\n' "$webui" >&2; return 1; }

	idp_ports="$(probe ports "$COMPOSE" idp)"
	[ -z "$idp_ports" ] ||
		{ echo "the idp publishes host ports and bypasses nginx:" >&2
		  printf '%s\n' "$idp_ports" >&2; return 1; }
	probe expose "$COMPOSE" idp | grep -qx 8443 ||
		{ echo "the idp does not expose 8443 to nginx" >&2; return 1; }

	# network_mode: host (or any other mode) would leave calc-net and reach
	# the host stack past nginx, with no ports key to show for it.
	mode="$(probe network-mode "$COMPOSE" idp)"
	[ -z "$mode" ] ||
		{ echo "the idp sets network_mode [$mode] and can bypass nginx" >&2; return 1; }
}

@test "a service network_mode of host is detected" {
	printf '%s\n' 'services:
  idp:
    image: ghcr.io/sebadob/rauthy:0.38.3
    network_mode: host' >"$BATS_TEST_TMPDIR/host.yml"
	mode="$(probe network-mode "$BATS_TEST_TMPDIR/host.yml" idp)"
	[ "$mode" = "host" ] ||
		{ echo "network_mode: host was not detected, got [$mode]" >&2; return 1; }
}

# unexpected_compose_files <dir>: compose files that podman compose would
# auto-load or merge next to the pinned podman-compose.yml, one per line.
# The base names matter because `podman-compose up` without -f picks them up
# silently (F1 of TASK-115).
unexpected_compose_files() {
	local dir=$1 name
	for name in \
		compose.yaml compose.yml docker-compose.yml docker-compose.yaml \
		podman-compose.override.yml podman-compose.override.yaml \
		compose.override.yml compose.override.yaml \
		docker-compose.override.yml docker-compose.override.yaml; do
		[ -e "$dir/$name" ] && printf '%s\n' "$name"
	done
	return 0
}

@test "no compose file selector bypasses the drift check" {
	# Positive control: the detector sees a file that would displace the
	# pin, so the empty result on the worktree root below is not vacuous.
	mkdir -p "$BATS_TEST_TMPDIR/control"
	: >"$BATS_TEST_TMPDIR/control/compose.yaml"
	unexpected_compose_files "$BATS_TEST_TMPDIR/control" | grep -qx compose.yaml ||
		{ echo "the auto-load detector misses compose.yaml" >&2; return 1; }

	found="$(unexpected_compose_files "$WT_ROOT")"
	[ -z "$found" ] ||
		{ echo "compose file(s) exist but this drift check only reads podman-compose.yml:" >&2
		  printf '%s\n' "$found" >&2; return 1; }

	# The entry point pins the file and must stay the only file selector.
	script="$WT_ROOT/scripts/compose-up.sh"
	[ -f "$script" ] || { echo "not found: $script" >&2; return 1; }
	grep -qE 'podman compose -f podman-compose\.yml' "$script" ||
		{ echo "scripts/compose-up.sh no longer pins -f podman-compose.yml; COMPOSE_FILE may now select the stack" >&2; return 1; }

	# A second -f would merge another file: './scripts/compose-up.sh
	# -f other.yml up' reaches the pin because the script ends on "$@"
	# (F2 of TASK-115).
	flag_count="$(grep -oE '(^|[[:space:]])-f([[:space:]]|$)' "$script" | grep -c . || true)"
	[ "$flag_count" -eq 1 ] ||
		{ echo "scripts/compose-up.sh carries $flag_count -f flags, exactly the pinned one is allowed:" >&2
		  grep -nE '(^|[[:space:]])-f([[:space:]]|$)' "$script" >&2; return 1; }

	# COMPOSE_FILE would select the stack behind the pin's back.
	if grep -q 'COMPOSE_FILE' "$script"; then
		{ echo "scripts/compose-up.sh references COMPOSE_FILE; the pin can be bypassed:" >&2
		  grep -n 'COMPOSE_FILE' "$script" >&2; return 1; }
	fi
}
