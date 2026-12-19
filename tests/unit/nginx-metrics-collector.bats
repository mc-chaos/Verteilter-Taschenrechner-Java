#!/usr/bin/env bats
# Proves that the OTel collector scrapes nginx's stub_status counters and
# exports them as OTLP metrics (TASK-40.9).
#
# TASK-40.8 made nginx expose stub_status on an internal listener (8081, not
# published by compose; see services/webui/nginx.conf). This test ties the
# collector configuration to that listener instead of hardcoding the port:
# it reads the stub_status port from nginx.conf and requires a receiver in
# config/otel-collector.yaml that scrapes exactly http://webui:<port>/stub_status.
# Both accepted receiver shapes are recognised:
#   * nginx.receiver:      endpoint: http://webui:<port>/stub_status
#   * prometheus.receiver: scrape_configs with metrics_path /stub_status and
#                          a static target webui:<port>
#
# AC1 (scraped and exported as OTLP metrics) is proven statically: a scrape
# receiver is routed by a metrics pipeline to an OTLP exporter whose endpoint
# is reachable from the host.
# AC2 (visible in otel-tui) is runtime. Statically testable is the path the
# metrics take: the exporter endpoint reaches the host where otel-tui runs,
# and no processor removes the nginx counters on the way. Reading them in
# otel-tui itself stays open and needs a running stack.

setup() {
	WT_ROOT="$(cd "$BATS_TEST_DIRNAME/../.." && pwd -P)"
	COLLECTOR="$WT_ROOT/config/otel-collector.yaml"
	NGINX_CONF="$WT_ROOT/services/webui/nginx.conf"
	[ -f "$COLLECTOR" ] ||
		fail "not found: $COLLECTOR"
	[ -f "$NGINX_CONF" ] ||
		fail "not found: $NGINX_CONF"
	command -v python3 >/dev/null 2>&1 || fail "python3 is required"
	python3 -c 'import yaml' 2>/dev/null ||
		fail "python3 with PyYAML is required (pip install pyyaml)"
}

# Ports on which nginx.conf serves stub_status, one per line. Comments are
# stripped first; a server without an explicit listen defaults to port 80.
stub_ports() {
	python3 - "$1" <<'PY'
import re
import sys

src = open(sys.argv[1]).read()
src = re.sub(r'#[^\n]*', '', src)


def blocks(text, keyword):
    for match in re.finditer(r'\b' + keyword + r'\b([^{;]*)\{', text):
        start = match.end() - 1
        depth = 0
        for index in range(start, len(text)):
            if text[index] == '{':
                depth += 1
            elif text[index] == '}':
                depth -= 1
                if depth == 0:
                    yield text[start + 1:index]
                    break


for body in blocks(src, 'server'):
    if not re.search(r'\bstub_status\s*;', body):
        continue
    listens = re.findall(r'\blisten\s+([^;]+);', body) or ['80']
    for spec in listens:
        spec = spec.split()[0]
        port = spec.rsplit(':', 1)[-1] if ':' in spec else spec
        if port.isdigit():
            print(port)
PY
}

# Every collector receiver that scrapes an nginx stub_status endpoint, one
# `<receiver>\t<kind>\t<host>\t<port>\t<path>` line per scrape.
scrape_targets() {
	python3 - "$1" <<'PY'
import sys
from urllib.parse import urlsplit

import yaml

cfg = yaml.safe_load(open(sys.argv[1])) or {}
for name, body in (cfg.get('receivers') or {}).items():
    kind = name.split('/')[0]
    body = body or {}
    if kind == 'nginx':
        endpoint = str(body.get('endpoint') or '')
        if '://' not in endpoint:
            endpoint = 'http://' + endpoint
        parts = urlsplit(endpoint)
        print('\t'.join([name, kind, parts.hostname or '',
                         str(parts.port or 80), parts.path or '/']))
    elif kind == 'prometheus':
        # The Prometheus receiver embeds the Prometheus config; older
        # spellings put scrape_configs directly under the receiver.
        prom = body.get('config') if isinstance(body.get('config'), dict) else body
        for job in prom.get('scrape_configs') or []:
            path = job.get('metrics_path', '/metrics')
            for static in job.get('static_configs') or []:
                for target in static.get('targets') or []:
                    host, _, port = str(target).partition(':')
                    print('\t'.join([name, kind, host,
                                     port or '80', path]))
PY
}

# The metrics pipelines, one `<name>\t<receivers>\t<exporters>\t<processors>`
# line each; the lists are comma-separated.
metrics_pipelines() {
	python3 - "$1" <<'PY'
import sys

import yaml

cfg = yaml.safe_load(open(sys.argv[1])) or {}
pipelines = (cfg.get('service') or {}).get('pipelines') or {}
for name, body in pipelines.items():
    if name.split('/')[0] != 'metrics':
        continue
    body = body or {}
    print('\t'.join([
        name,
        ','.join(body.get('receivers') or []),
        ','.join(body.get('exporters') or []),
        ','.join(body.get('processors') or []),
    ]))
PY
}

# Endpoint of every OTLP exporter, one `<exporter>\t<endpoint>` line each.
exporter_endpoints() {
	python3 - "$1" <<'PY'
import sys

import yaml

cfg = yaml.safe_load(open(sys.argv[1])) or {}
for name, body in (cfg.get('exporters') or {}).items():
    if name.split('/')[0] not in ('otlp', 'otlphttp'):
        continue
    endpoint = (body or {}).get('endpoint') or ''
    print('\t'.join([name, str(endpoint)]))
PY
}

# Processors on a metrics pipeline that may remove the nginx counters, or a
# disabled nginx receiver metric, one line each. Any mention of nginx in a
# filtering processor counts as suspicious: the metrics are the proof object.
metrics_droppers() {
	python3 - "$1" <<'PY'
import sys

import yaml

cfg = yaml.safe_load(open(sys.argv[1])) or {}
processors = cfg.get('processors') or {}
filtering = {'filter', 'attributes', 'transform', 'metricstransform'}
seen = set()
for name, body in ((cfg.get('service') or {}).get('pipelines') or {}).items():
    if name.split('/')[0] != 'metrics':
        continue
    for processor in (body or {}).get('processors') or []:
        if processor in seen:
            continue
        seen.add(processor)
        if processor.split('/')[0] not in filtering:
            continue
        text = yaml.safe_dump(processors.get(processor)).lower()
        if 'nginx' in text:
            print('processor:' + processor)
for name, body in (cfg.get('receivers') or {}).items():
    if name.split('/')[0] != 'nginx':
        continue
    metrics = (body or {}).get('metrics') or {}
    if isinstance(metrics, dict):
        for metric, enabled in metrics.items():
            if enabled in (False, 'disabled', 0):
                print('receiver:%s:%s' % (name, metric))
PY
}

# Host part of an exporter endpoint, e.g. "host.containers.internal:4317"
# or "http://host.containers.internal:4318" -> host.containers.internal.
endpoint_host() {
	local endpoint="$1" rest
	rest="${endpoint#*://}"
	rest="${rest%%/*}"
	case "$rest" in
		\[*\]*) rest="${rest#\[}"; printf '%s' "${rest%%\]*}" ;;
		*) printf '%s' "${rest%%:*}" ;;
	esac
}

# The host otel-tui runs on, as seen from inside the collector container.
host_reachable() {
	case "$1" in
		"" | host.containers.internal | host.docker.internal | localhost | 127.0.0.1)
			return 0 ;;
	esac
	return 1
}

@test "the collector scrapes the nginx stub_status endpoint on the webui" {
	mapfile -t ports < <(stub_ports "$NGINX_CONF")
	[ "${#ports[@]}" -gt 0 ] ||
		{ echo "nginx.conf serves no stub_status endpoint" >&2; return 1; }

	mapfile -t scrapes < <(scrape_targets "$COLLECTOR")
	[ "${#scrapes[@]}" -gt 0 ] ||
		{ echo "the collector has no nginx or prometheus receiver scraping stub_status" >&2; return 1; }

	for line in "${scrapes[@]}"; do
		IFS=$'\t' read -r name kind host port path <<<"$line"
		[ "$path" = "/stub_status" ] || continue
		[ "$host" = "webui" ] || continue
		for expected in "${ports[@]}"; do
			[ "$port" = "$expected" ] || continue
			printf 'scraped by %s (%s): http://webui:%s/stub_status\n' \
				"$name" "$kind" "$port"
			return 0
		done
	done
	{
		echo "no receiver scrapes http://webui:<stub_status port>/stub_status" >&2
		echo "stub_status ports in nginx.conf: ${ports[*]}" >&2
		echo "configured scrape targets:" >&2
		printf '%s\n' "${scrapes[@]}" >&2
		return 1
	}
}

# shellcheck disable=SC2317 # bats invokes @test blocks indirectly
@test "the metrics pipeline routes the nginx counters to a host-reachable OTLP exporter" {
	mapfile -t scrapes < <(scrape_targets "$COLLECTOR")
	[ "${#scrapes[@]}" -gt 0 ] ||
		{ echo "the collector has no receiver scraping nginx stub_status" >&2; return 1; }
	scrape_receivers="$(printf '%s\n' "${scrapes[@]}" | cut -f1 | sort -u)"

	mapfile -t endpoints < <(exporter_endpoints "$COLLECTOR")

	while IFS=$'\t' read -r pipeline receivers exporters _; do
		IFS=',' read -ra names <<<"$receivers"
		routed=""
		for name in "${names[@]}"; do
			grep -qx "$name" <<<"$scrape_receivers" && routed="$name"
		done
		[ -n "$routed" ] || continue
		IFS=',' read -ra outs <<<"$exporters"
		for out in "${outs[@]}"; do
			case "$out" in
				otlp | otlp/* | otlphttp | otlphttp/*) ;;
				*) continue ;;
			esac
			endpoint="$(printf '%s\n' "${endpoints[@]}" | awk -F '\t' -v n="$out" '$1 == n { print $2 }')"
			host="$(endpoint_host "$endpoint")"
			host_reachable "$host" || {
				echo "pipeline $pipeline exports via $out to [$endpoint]; host [$host] is not reachable from the host otel-tui runs on" >&2
				return 1
			}
			printf 'pipeline %s: %s -> %s (%s)\n' "$pipeline" "$routed" "$out" "${endpoint:-default localhost:4317}"
			return 0
		done
	done < <(metrics_pipelines "$COLLECTOR")

	{
		echo "no metrics pipeline routes the nginx scrape receiver to an OTLP exporter" >&2
		echo "scrape receivers: $(printf '%s\n' "$scrape_receivers" | tr '\n' ' ')" >&2
		metrics_pipelines "$COLLECTOR" >&2
		return 1
	}
}

# shellcheck disable=SC2317 # bats invokes @test blocks indirectly
@test "the collector does not drop the nginx performance metrics before export" {
	mapfile -t scrapes < <(scrape_targets "$COLLECTOR")
	[ "${#scrapes[@]}" -gt 0 ] ||
		{ echo "the collector has no receiver scraping nginx stub_status" >&2; return 1; }

	mapfile -t droppers < <(metrics_droppers "$COLLECTOR")
	[ "${#droppers[@]}" -eq 0 ] ||
		{
			echo "the metrics path may remove the nginx counters:" >&2
			printf '%s\n' "${droppers[@]}" >&2
			return 1
		}
}
