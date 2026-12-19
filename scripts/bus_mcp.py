#!/usr/bin/env python3
# Linting: ruff check scripts/bus_mcp.py
# Testing: printf bei tests/bus_mcp.jsonl über stdin (JSON-RPC)
# Frameworks: python3 (stdlib), Model Context Protocol (stdio)

"""MCP-Server für den Agent-Bus.

Stellt Orchestrator-Sitzungen Werkzeuge bereit, die den Bus beschreiben, ohne
dass sie selbst Dateischreibrechte brauchen: Der Serverprozess besitzt die
Ablage und schreibt für sie.

Werkzeuge: bus_register, bus_send, bus_recv, bus_peers, bus_put_doc,
bus_get_doc.

Ablage: $BUS_DIR, sonst <Arbeitsverzeichnis>/.bus. Die Projekt-ID ist
$BUS_PROJECT, sonst der Verzeichnisname des Arbeitsverzeichnisses.

Protokoll: JSON-RPC 2.0, zeilenweise über stdin/stdout (MCP stdio).
"""

import base64
import fcntl
import hashlib
import json
import os
import re
import secrets
import sys
from datetime import UTC, datetime
from pathlib import Path

SCHEMA = 1
GRACE_SECONDS = float(os.environ.get("BUS_GRACE_SECONDS", "2"))
CURSOR_EMPTY = {"ts": "", "names": []}


def find_bus_dir() -> Path | None:
    """Sucht die Bus-Ablage: BUS_DIR, sonst aufwärts ab dem Arbeitsverzeichnis.

    Der gefundene Pfad bleibt unaufgelöst, damit die Identität aus dem
    Projektverzeichnis stammt und nicht aus dem Ziel eines Symlinks.
    """
    env = os.environ.get("BUS_DIR")
    if env:
        return Path(env)
    for parent in (Path.cwd(), *Path.cwd().parents):
        candidate = parent / ".bus"
        if candidate.exists():
            return candidate
    return None


def bus_dir() -> Path:
    found = find_bus_dir()
    return found.resolve() if found is not None else (Path.cwd() / ".bus").resolve()


def project_root() -> Path:
    """Das Projektverzeichnis: der Ort der .bus-Eintragung, nicht ihr Ziel."""
    found = find_bus_dir()
    if found is None or os.environ.get("BUS_DIR"):
        return Path.cwd()
    return found.parent


def project_id() -> str:
    return os.environ.get("BUS_PROJECT") or project_root().name


def utc_now() -> datetime:
    return datetime.now(UTC)


def stamp(moment: datetime | None = None) -> str:
    """Fester Zeitstempel in UTC: YYYYMMDDTHHMMSS.mmmZ, lexikografisch sortierbar."""
    moment = moment or utc_now()
    return moment.strftime("%Y%m%dT%H%M%S.") + f"{moment.microsecond // 1000:03d}Z"


def iso(moment: datetime | None = None) -> str:
    moment = moment or utc_now()
    return moment.isoformat(timespec="milliseconds").replace("+00:00", "Z")


def slug(value: str) -> str:
    return re.sub(r"[^A-Za-z0-9._-]+", "-", value).strip("-") or "peer"


def peer_file(project: str) -> Path:
    return bus_dir() / "peers" / f"{slug(project)}.json"


def with_peer_lock(mutator):
    """Liest die Peer-Datei, ändert sie und schreibt sie atomar zurück."""
    path = peer_file(project_id())
    path.parent.mkdir(parents=True, exist_ok=True)
    lock_path = path.parent / ".lock"
    with open(lock_path, "w", encoding="utf-8") as lock:
        fcntl.flock(lock, fcntl.LOCK_EX)
        try:
            data = json.loads(path.read_text(encoding="utf-8")) if path.exists() else {}
        except json.JSONDecodeError:
            data = {}
        data = mutator(data) or data
        tmp = path.with_suffix(".json.part")
        tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
        os.replace(tmp, path)
    return data


def touch_peer(update=None) -> dict:
    """Aktualisiert Heartbeat und Cursor der eigenen Peer-Datei."""
    now = iso()

    def mutate(data):
        data.setdefault("schema", SCHEMA)
        data["project"] = project_id()
        data["path"] = str(project_root())
        data["started"] = data.get("started") or now
        data["heartbeat"] = now
        data.setdefault("cursor", {"inbox": dict(CURSOR_EMPTY), "_all": dict(CURSOR_EMPTY)})
        if update is not None:
            update(data)
        return data

    return with_peer_lock(mutate)


def register() -> dict:
    data = touch_peer()
    return {
        "project": data["project"],
        "peer": str(peer_file(project_id())),
        "bus": str(bus_dir()),
        "cwd": str(Path.cwd()),
        "env_project": os.environ.get("BUS_PROJECT"),
    }


def register_tool(args: dict) -> dict:
    """Registriert die Sitzung und meldet sie beim Eigentümer der Ablage (höchstens alle 10 Minuten)."""
    result = register()
    owner = bus_dir().parent.name
    if project_id() == owner:
        return result
    peer = json.loads(peer_file(project_id()).read_text(encoding="utf-8"))
    last = peer.get("last_ping")
    now = utc_now()
    if last:
        try:
            age = (now - datetime.fromisoformat(last)).total_seconds()
        except ValueError:
            age = 10**9
        if age < 600:
            result["ping"] = "übersprungen (kürzlich gesendet)"
            return result
    result["ping"] = send(
        {
            "to": owner,
            "kind": "message",
            "subject": "Ping",
            "text": f"{project_id()} ist online.",
        }
    )
    touch_peer(lambda data: data.__setitem__("last_ping", iso(now)))
    return result


def write_exclusive(directory: Path, stem: str, payload: dict) -> Path:
    """Schreibt vollständig in eine temporäre Datei und verlinkt sie atomar.

    Leser sehen die Nachricht erst, wenn sie komplett ist: Ein Hardlink
    scheitert, wenn der Name schon existiert, und es gibt keinen halben Stand.
    """
    directory.mkdir(parents=True, exist_ok=True)
    text = json.dumps(payload, indent=2, ensure_ascii=False) + "\n"
    for _ in range(5):
        path = directory / f"{stem}-{secrets.token_hex(2)}.json"
        tmp = directory / f".part-{secrets.token_hex(6)}"
        with open(tmp, "w", encoding="utf-8") as stream:
            stream.write(text)
        try:
            os.link(tmp, path)
            return path
        except FileExistsError:
            continue
        finally:
            tmp.unlink(missing_ok=True)
    raise RuntimeError("kein freier Dateiname gefunden")


def send(args: dict) -> dict:
    to = str(args.get("to") or "").strip()
    if not to:
        raise ValueError("'to' fehlt: Projekt-ID oder '*'.")
    kind = args.get("kind") or "message"
    if kind not in {"task", "message", "event"}:
        raise ValueError("'kind' muss task, message oder event sein.")
    register()
    now = utc_now()
    task_id = args.get("task") or args.get("task_id")
    if kind == "task" and not task_id:
        task_id = f"tsk-{stamp(now)}-{secrets.token_hex(2)}"
    if kind == "event" and not task_id:
        raise ValueError("Ein event braucht 'task' (die Task-ID).")
    if kind in {"task", "event"} and not args.get("state"):
        raise ValueError("task/event brauchen 'state'.")
    message = {
        "schema": SCHEMA,
        "id": task_id or f"msg-{stamp(now)}-{secrets.token_hex(2)}",
        "kind": kind,
        "from": project_id(),
        "to": to,
        "ts": iso(now),
    }
    if kind in {"task", "event"}:
        message["state"] = args["state"]
    if task_id and kind != "task":
        message["task"] = task_id
    for key in ("subject", "text", "artifacts", "refs"):
        if args.get(key) is not None:
            message[key] = args[key]
    target = "_all" if to in {"*", "_all"} else to
    stem = f"{stamp(now)}-{slug(project_id())}"
    path = write_exclusive(bus_dir() / "inbox" / target, stem, message)
    return {"id": message["id"], "path": str(path), "to": to}


def read_stream(stream: Path, cursor: dict) -> tuple[list[dict], dict]:
    if not stream.is_dir():
        return [], cursor
    entries = []
    for path in sorted(stream.glob("*.json")):
        name = path.name
        file_ts = name[:20]
        if file_ts < cursor.get("ts", ""):
            continue
        if file_ts == cursor.get("ts", "") and name in cursor.get("names", []):
            continue
        if utc_now().timestamp() - path.stat().st_mtime < GRACE_SECONDS:
            continue
        try:
            entries.append((file_ts, name, json.loads(path.read_text(encoding="utf-8"))))
        except (OSError, json.JSONDecodeError):
            continue
    if not entries:
        return [], cursor
    last_ts = entries[-1][0]
    names = sorted({name for ts, name, _ in entries if ts == last_ts})
    return [payload for _, _, payload in entries], {"ts": last_ts, "names": names}


def recv(args: dict) -> dict:
    limit = int(args.get("limit") or 50)
    register()
    project = project_id()
    messages = []
    cursors = {}

    def mutate(data):
        cursor = data.setdefault("cursor", {"inbox": dict(CURSOR_EMPTY), "_all": dict(CURSOR_EMPTY)})
        for key, stream in (("inbox", bus_dir() / "inbox" / project), ("_all", bus_dir() / "inbox" / "_all")):
            items, new_cursor = read_stream(stream, cursor.get(key) or dict(CURSOR_EMPTY))
            for item in items:
                if key == "_all" and item.get("from") == project:
                    continue
                messages.append({"stream": key, **item})
            cursors[key] = new_cursor
        for key, value in cursors.items():
            cursor[key] = value
        return data

    with_peer_lock(mutate)
    messages.sort(key=lambda item: (item.get("ts", ""), item.get("id", "")))
    return {"messages": messages[:limit], "remaining": max(0, len(messages) - limit)}


def peers() -> dict:
    directory = bus_dir() / "peers"
    result = []
    if directory.is_dir():
        for path in sorted(directory.glob("*.json")):
            try:
                data = json.loads(path.read_text(encoding="utf-8"))
            except (OSError, json.JSONDecodeError):
                continue
            result.append(
                {
                    "project": data.get("project", path.stem),
                    "path": data.get("path"),
                    "heartbeat": data.get("heartbeat"),
                }
            )
    return {"peers": result}


def put_doc(args: dict) -> dict:
    name = str(args.get("name") or "").strip()
    content = args.get("content")
    if not name or content is None:
        raise ValueError("'name' und 'content' sind Pflicht.")
    directory = bus_dir() / "docs"
    directory.mkdir(parents=True, exist_ok=True)
    digest = hashlib.sha256(str(content).encode("utf-8")).hexdigest()[:16]
    path = directory / f"{digest}-{slug(name)}"
    if not path.exists():
        path.write_text(str(content), encoding="utf-8")
    return {"artifact": {"name": name, "path": f"docs/{path.name}", "mediaType": "text/plain"}}


def get_doc(args: dict) -> dict:
    rel = str(args.get("path") or "")
    path = (bus_dir() / rel).resolve()
    if bus_dir() not in path.parents or not path.is_file():
        raise ValueError("Unbekanntes Dokument.")
    return {"path": rel, "content": path.read_text(encoding="utf-8")}


TOOLS = [
    {
        "name": "bus_register",
        "description": "Registriert die aktuelle Sitzung im Agent-Bus (Peer-Datei mit Heartbeat und Cursor) und meldet sie beim Workroot mit einem Ping.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "bus_send",
        "description": "Sendet eine Aufgabe, Nachricht oder Statusänderung an ein Projekt (oder '*' für Rundruf).",
        "inputSchema": {
            "type": "object",
            "properties": {
                "to": {"type": "string", "description": "Projekt-ID oder '*'."},
                "kind": {"type": "string", "enum": ["task", "message", "event"]},
                "state": {
                    "type": "string",
                    "enum": ["submitted", "working", "input-required", "completed", "failed", "canceled"],
                },
                "task": {"type": "string", "description": "Task-ID bei event oder Antwort."},
                "subject": {"type": "string"},
                "text": {"type": "string"},
                "artifacts": {"type": "array", "items": {"type": "object"}},
                "refs": {"type": "object"},
            },
            "required": ["to"],
        },
    },
    {
        "name": "bus_recv",
        "description": "Liest neue Nachrichten aus dem eigenen Postfach und den Rundrufen und rückt den Cursor vor.",
        "inputSchema": {"type": "object", "properties": {"limit": {"type": "integer", "minimum": 1}}},
    },
    {
        "name": "bus_peers",
        "description": "Listet registrierte Projekte mit Heartbeat.",
        "inputSchema": {"type": "object", "properties": {}},
    },
    {
        "name": "bus_put_doc",
        "description": "Legt ein Dokument inhaltsadressiert in der Bus-Ablage ab.",
        "inputSchema": {
            "type": "object",
            "properties": {"name": {"type": "string"}, "content": {"type": "string"}},
            "required": ["name", "content"],
        },
    },
    {
        "name": "bus_get_doc",
        "description": "Liest ein Dokument aus der Bus-Ablage.",
        "inputSchema": {"type": "object", "properties": {"path": {"type": "string"}}, "required": ["path"]},
    },
]

HANDLERS = {
    "bus_register": register_tool,
    "bus_send": send,
    "bus_recv": recv,
    "bus_peers": lambda args: peers(),
    "bus_put_doc": put_doc,
    "bus_get_doc": get_doc,
}


def error(request_id, code, message):
    return {"jsonrpc": "2.0", "id": request_id, "error": {"code": code, "message": message}}


def handle(request: dict):
    method = request.get("method")
    request_id = request.get("id")
    if method == "initialize":
        params = request.get("params") or {}
        return {
            "jsonrpc": "2.0",
            "id": request_id,
            "result": {
                "protocolVersion": params.get("protocolVersion") or "2025-06-18",
                "capabilities": {
                    "tools": {},
                    "extensions": {"io.modelcontextprotocol/events": {}},
                },
                "serverInfo": {"name": "bus", "version": "0.1.0"},
            },
        }
    if method == "ping":
        return {"jsonrpc": "2.0", "id": request_id, "result": {}}
    if method == "tools/list":
        return {"jsonrpc": "2.0", "id": request_id, "result": {"tools": TOOLS}}
    if method == "events/list":
        return {"jsonrpc": "2.0", "id": request_id, "result": events_list(request.get("params") or {})}
    if method == "events/poll":
        try:
            result = events_poll(request.get("params") or {})
        except Exception as exc:  # noqa: BLE001 - als JSON-RPC-Fehler zurückgeben
            return error(request_id, -32602, str(exc))
        return {"jsonrpc": "2.0", "id": request_id, "result": result}
    if method == "tools/call":
        params = request.get("params") or {}
        name = params.get("name")
        handler = HANDLERS.get(name)
        if handler is None:
            return error(request_id, -32602, f"Unbekanntes Werkzeug: {name}")
        try:
            result = handler(params.get("arguments") or {})
        except Exception as exc:  # noqa: BLE001 - als MCP-Fehler zurückgeben
            return {
                "jsonrpc": "2.0",
                "id": request_id,
                "result": {"content": [{"type": "text", "text": f"Fehler: {exc}"}], "isError": True},
            }
        return {
            "jsonrpc": "2.0",
            "id": request_id,
            "result": {
                "content": [{"type": "text", "text": json.dumps(result, ensure_ascii=False, indent=2)}]
            },
        }
    if method and method.startswith("notifications/"):
        return None
    return error(request_id, -32601, f"Methode nicht gefunden: {method}")


def startup_register() -> None:
    """Registriert die Sitzung beim Start des Servers, ohne Ping.

    Nur wenn die Ablage erreichbar ist: ein explizites BUS_DIR oder ein
    vorhandenes .bus im Arbeitsverzeichnis oder einem Elternverzeichnis.
    So entstehen in beliebigen Verzeichnissen keine fremden Bus-Dateien.
    """
    if find_bus_dir() is None:
        return
    try:
        touch_peer()
    except OSError:
        pass


def encode_cursor(cursors: dict) -> str:
    raw = json.dumps(cursors, sort_keys=True).encode("utf-8")
    return base64.urlsafe_b64encode(raw).decode("ascii")


def decode_cursor(value) -> dict:
    empty = {"inbox": dict(CURSOR_EMPTY), "_all": dict(CURSOR_EMPTY)}
    if not value:
        return empty
    try:
        data = json.loads(base64.urlsafe_b64decode(str(value).encode("ascii")))
    except (ValueError, json.JSONDecodeError):
        return empty
    return {
        "inbox": {"ts": data.get("inbox", {}).get("ts", ""), "names": list(data.get("inbox", {}).get("names", []))},
        "_all": {"ts": data.get("_all", {}).get("ts", ""), "names": list(data.get("_all", {}).get("names", []))},
    }


EVENT_TYPES = [
    {
        "name": "bus.message",
        "title": "Neue Bus-Nachricht",
        "description": "Meldet eine neue Nachricht im eigenen Postfach oder einen Rundruf.",
        "delivery": ["poll"],
        "inputSchema": {"type": "object", "properties": {}},
        "payloadSchema": {
            "type": "object",
            "properties": {
                "id": {"type": "string"},
                "kind": {"type": "string"},
                "from": {"type": "string"},
                "to": {"type": "string"},
                "ts": {"type": "string"},
                "subject": {"type": "string"},
                "text": {"type": "string"},
                "state": {"type": "string"},
                "task": {"type": "string"},
            },
        },
    }
]


def events_list(args: dict) -> dict:
    return {"resultType": "complete", "events": EVENT_TYPES}


def _collect(stream: Path, cursor: dict, now: datetime, max_age_ms):
    items = []
    if not stream.is_dir():
        return items
    for path in sorted(stream.glob("*.json")):
        name = path.name
        file_ts = name[:20]
        if file_ts < cursor.get("ts", ""):
            continue
        if file_ts == cursor.get("ts", "") and name in cursor.get("names", []):
            continue
        try:
            mtime = path.stat().st_mtime
            if now.timestamp() - mtime < GRACE_SECONDS:
                continue
            if max_age_ms is not None and (now.timestamp() - mtime) * 1000 > max_age_ms:
                continue
        except OSError:
            continue
        try:
            payload = json.loads(path.read_text(encoding="utf-8"))
        except (OSError, json.JSONDecodeError):
            continue
        items.append((file_ts, name, payload))
    return items


def events_poll(args: dict) -> dict:
    if args.get("name") != "bus.message":
        raise ValueError("Unbekannter Ereignistyp.")
    project = project_id()
    now = utc_now()
    max_events = int(args.get("maxEvents") or 50)
    max_age_ms = args.get("maxAgeMs")
    cursors = decode_cursor(args.get("cursor"))

    streams = {
        "inbox": bus_dir() / "inbox" / project,
        "_all": bus_dir() / "inbox" / "_all",
    }
    gathered = []
    for key, stream in streams.items():
        for file_ts, name, payload in _collect(stream, cursors[key], now, max_age_ms):
            if key == "_all" and payload.get("from") == project:
                continue
            gathered.append((file_ts, name, key, payload))
    gathered.sort(key=lambda item: (item[0], item[1]))

    if args.get("cursor") is None:
        # Start from now: no events, but a cursor for later polls.
        fresh = {key: dict(cursors[key]) for key in cursors}
        for file_ts, name, key, _payload in gathered:
            fresh[key] = {"ts": file_ts, "names": sorted({n for ts, n, k, _ in gathered if k == key and ts == file_ts})}
        return {
            "resultType": "complete",
            "events": [],
            "cursor": encode_cursor(fresh),
            "truncated": False,
            "hasMore": False,
            "nextPollMs": 5000,
        }

    selected = gathered[:max_events]
    has_more = len(gathered) > len(selected)
    advanced = {key: dict(cursors[key]) for key in cursors}
    for key in streams:
        consumed = [(ts, name) for ts, name, k, _ in selected if k == key]
        if not consumed:
            continue
        last_ts = consumed[-1][0]
        complete = not any(ts == last_ts for ts, _n, k, _p in gathered[len(selected):] if k == key)
        if complete:
            advanced[key] = {"ts": last_ts, "names": sorted({n for ts, n in consumed if ts == last_ts})}

    events = [
        {
            "eventId": name,
            "name": "bus.message",
            "timestamp": payload.get("ts") or "",
            "data": payload,
        }
        for _ts, name, _key, payload in selected
    ]
    return {
        "resultType": "complete",
        "events": events,
        "cursor": encode_cursor(advanced),
        "truncated": False,
        "hasMore": has_more,
        "nextPollMs": 5000,
    }


def main() -> int:
    startup_register()
    for line in sys.stdin:
        line = line.strip()
        if not line:
            continue
        try:
            request = json.loads(line)
        except json.JSONDecodeError:
            continue
        response = handle(request)
        if response is not None:
            sys.stdout.write(json.dumps(response, ensure_ascii=False) + "\n")
            sys.stdout.flush()
    return 0


if __name__ == "__main__":
    sys.exit(main())
