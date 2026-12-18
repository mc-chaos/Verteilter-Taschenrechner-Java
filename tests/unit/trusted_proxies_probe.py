#!/usr/bin/env python3
"""Format-robust queries on a compose file for the trusted-proxy drift test.

The bats test used to grep the YAML text, which made it sensitive to the
spelling of a semantically identical configuration: quoted keys or values,
inline comments, the mapping form of ``environment`` with a list value, or
YAML merge keys were reported as drift although the configuration was
correct. This helper loads the document with a real YAML parser, so every
equivalent spelling resolves to the same fact.

Subcommands (tab-separated facts, one per line):

  env-all <file> <KEY>           service<TAB>value for every defining service
  env <file> <service> <KEY>     value, one per line
  image <file> <service>         image reference
  ports <file> [service]        service<TAB>port entry
  expose <file> <service>       expose entries
  network-mode <file> <service> network_mode (empty line when unset)
  cfg-all <file> <KEY>          dotted.path<TAB>value for every matching key

cfg-all parses the Rauthy configuration as TOML (tomllib), so a section, a
dotted key, a quoted key, whitespace and an inline comment resolve to the
same fact and comments are not definitions. Key matching is
case-insensitive to bridge the lowercase config key and the uppercase
environment alias (trusted_proxies / TRUSTED_PROXIES).
"""

import sys
import tomllib

import yaml


def load(path):
    with open(path, encoding="utf-8") as handle:
        return yaml.safe_load(handle) or {}


def services(doc):
    return doc.get("services") or {}


def scalar(value):
    if value is None:
        return "<unset>"
    if isinstance(value, list):
        return ",".join(scalar(item) for item in value)
    if isinstance(value, bool):
        return "true" if value else "false"
    return str(value)


def env_items(environment):
    """Normalise the list and the mapping form of a compose environment."""
    if environment is None:
        return []
    if isinstance(environment, dict):
        return [(str(key), scalar(value)) for key, value in environment.items()]
    items = []
    for entry in environment:
        if isinstance(entry, dict):
            items.extend((str(key), scalar(value)) for key, value in entry.items())
            continue
        text = str(entry)
        if "=" in text:
            key, value = text.split("=", 1)
            items.append((key, scalar(value)))
        else:
            items.append((text, "<unset>"))
    return items


def env_values(service, key):
    for name, value in env_items(service.get("environment")):
        if name == key:
            yield value


def flatten(node, prefix=""):
    """Yield (dotted path, value) for every leaf of a parsed TOML document."""
    for key, value in node.items():
        path = f"{prefix}{key}"
        if isinstance(value, dict):
            yield from flatten(value, path + ".")
        else:
            yield path, value


def port_entry(entry):
    if isinstance(entry, dict):
        target = entry.get("target", "")
        published = entry.get("published")
        if published is None:
            return str(target)
        return f"{published}:{target}"
    return str(entry)


def main(argv):
    if len(argv) < 3:
        sys.exit("usage: trusted_proxies_probe.py <command> <file> [args]")
    command, path = argv[1], argv[2]

    if command == "cfg-all":
        if len(argv) < 4:
            sys.exit("usage: trusted_proxies_probe.py cfg-all <file> <KEY>")
        key = argv[3].lower()
        with open(path, "rb") as handle:
            doc = tomllib.load(handle)
        for dotted, value in flatten(doc):
            if dotted.rsplit(".", 1)[-1].lower() == key:
                print(f"{dotted}\t{scalar(value)}")
        return

    svcs = services(load(path))

    if command == "env-all":
        key = argv[3]
        for name, service in svcs.items():
            for value in env_values(service or {}, key):
                print(f"{name}\t{value}")
    elif command == "env":
        name, key = argv[3], argv[4]
        for value in env_values(svcs.get(name) or {}, key):
            print(value)
    elif command == "image":
        print((svcs.get(argv[3]) or {}).get("image", ""))
    elif command == "ports":
        only = argv[3] if len(argv) > 3 else None
        for name, service in svcs.items():
            if only is not None and name != only:
                continue
            for entry in (service or {}).get("ports") or []:
                print(f"{name}\t{port_entry(entry)}")
    elif command == "expose":
        for entry in (svcs.get(argv[3]) or {}).get("expose") or []:
            print(scalar(entry))
    elif command == "network-mode":
        print((svcs.get(argv[3]) or {}).get("network_mode") or "")
    else:
        sys.exit(f"unknown command: {command}")


if __name__ == "__main__":
    main(sys.argv)
