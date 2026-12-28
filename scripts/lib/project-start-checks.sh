#!/usr/bin/env bash
# Linting: shellcheck scripts/lib/project-start-checks.sh
# Testing: bash -n scripts/lib/project-start-checks.sh
# Frameworks: bash, git, python3 (optional)
#
# Shared project-start check logic. Sourced by
# .githooks/hooks/pre-commit/070-project-start and scripts/doctor.sh.
# The library does not set -e; the caller decides.

PROJECT_START_MARKER_DIR="docs/projekt-start"

project_start_marker_keys() {
  printf '%s\n' \
    fragen runtime versionsmanager paketmanager testframework webui datenbank \
    schnittstellen deployment namenskonventionen abnahmekriterien lsp-runtime \
    mcp-runtime
}

_project_start_waiver_file() {
  # $1 repo_root, $2 key
  printf '%s' "$1/$PROJECT_START_MARKER_DIR/$2-entfaellt.ok"
}

_project_start_is_waived() {
  # $1 repo_root, $2 key
  local f
  f="$(_project_start_waiver_file "$1" "$2")"
  [ -f "$f" ] && [ -s "$f" ]
}

project_start_direct_checks() {
  # $1 repo_root. Prints MISSING/OK per item. Exit 0 when all ok, else 1.
  local repo_root="$1"
  local rc=0
  local key

  # git-repo
  key="git-repo"
  if _project_start_is_waived "$repo_root" "$key"; then
    echo "OK $key (waived: $PROJECT_START_MARKER_DIR/$key-entfaellt.ok)"
  elif git -C "$repo_root" rev-parse --git-dir > /dev/null 2>&1; then
    echo "OK $key"
  else
    echo "MISSING $key Git repository not detected"
    rc=1
  fi

  # backlog
  key="backlog"
  if _project_start_is_waived "$repo_root" "$key"; then
    echo "OK $key (waived: $PROJECT_START_MARKER_DIR/$key-entfaellt.ok)"
  elif [ -d "$repo_root/backlog" ]; then
    echo "OK $key"
  else
    echo "MISSING $key directory $repo_root/backlog missing"
    rc=1
  fi

  # milestone-m1
  key="milestone-m1"
  if _project_start_is_waived "$repo_root" "$key"; then
    echo "OK $key (waived: $PROJECT_START_MARKER_DIR/$key-entfaellt.ok)"
  elif command -v backlog > /dev/null 2>&1; then
    if (cd "$repo_root" && backlog milestone list --plain 2> /dev/null | grep -q 'M1'); then
      echo "OK $key"
    else
      echo "MISSING $key milestone M1 not in 'backlog milestone list'"
      rc=1
    fi
  else
    echo "MISSING $key backlog CLI missing"
    rc=1
  fi

  # gh
  key="gh"
  if command -v gh > /dev/null 2>&1; then
    if gh auth status > /dev/null 2>&1; then
      echo "OK $key"
    else
      echo "MISSING $key gh not logged in"
      rc=1
    fi
  else
    echo "MISSING $key gh not installed"
    rc=1
  fi

  # lsp-config
  key="lsp-config"
  if _project_start_is_waived "$repo_root" "$key"; then
    echo "OK $key (waived: $PROJECT_START_MARKER_DIR/$key-entfaellt.ok)"
  else
    _lsp_ok=0
    if [ -f "$repo_root/opencode.jsonc" ]; then
      if command -v python3 > /dev/null 2>&1; then
        if python3 - "$repo_root/opencode.jsonc" << 'PY' > /dev/null 2>&1
import json, sys
src = open(sys.argv[1], encoding="utf-8").read()
out = []
i = 0
n = len(src)
in_str = False
while i < n:
    c = src[i]
    if in_str:
        out.append(c)
        if c == "\\" and i + 1 < n:
            out.append(src[i + 1])
            i += 2
            continue
        if c == "\"":
            in_str = False
        i += 1
        continue
    if c == "\"":
        in_str = True
        out.append(c)
        i += 1
        continue
    if c == "/" and i + 1 < n and src[i + 1] == "/":
        j = src.find("\n", i)
        if j < 0:
            break
        i = j
        continue
    if c == "/" and i + 1 < n and src[i + 1] == "*":
        j = src.find("*/", i + 2)
        if j < 0:
            break
        i = j + 2
        continue
    out.append(c)
    i += 1
data = json.loads("".join(out))
lsp = data.get("lsp", None)
raise SystemExit(0 if (lsp is True or isinstance(lsp, dict)) else 1)
PY
        then
          _lsp_ok=1
        fi
      elif grep -q '"lsp"' "$repo_root/opencode.jsonc"; then
        _lsp_ok=1
      fi
    fi
    if [ "$_lsp_ok" -eq 1 ]; then
      echo "OK $key"
    else
      if command -v python3 > /dev/null 2>&1; then
        echo "MISSING $key opencode.jsonc has no valid lsp key"
      else
        echo "MISSING $key opencode.jsonc has no lsp key (text check, python3 missing)"
      fi
      rc=1
    fi
  fi

  # mcp-config
  key="mcp-config"
  if _project_start_is_waived "$repo_root" "$key"; then
    echo "OK $key (waived: $PROJECT_START_MARKER_DIR/$key-entfaellt.ok)"
  else
    _mcp_ok=0
    if [ -f "$repo_root/opencode.jsonc" ]; then
      if command -v python3 > /dev/null 2>&1; then
        if python3 - "$repo_root/opencode.jsonc" << 'PY' > /dev/null 2>&1
import json, sys
src = open(sys.argv[1], encoding="utf-8").read()
out = []
i = 0
n = len(src)
in_str = False
while i < n:
    c = src[i]
    if in_str:
        out.append(c)
        if c == "\\" and i + 1 < n:
            out.append(src[i + 1])
            i += 2
            continue
        if c == "\"":
            in_str = False
        i += 1
        continue
    if c == "\"":
        in_str = True
        out.append(c)
        i += 1
        continue
    if c == "/" and i + 1 < n and src[i + 1] == "/":
        j = src.find("\n", i)
        if j < 0:
            break
        i = j
        continue
    if c == "/" and i + 1 < n and src[i + 1] == "*":
        j = src.find("*/", i + 2)
        if j < 0:
            break
        i = j + 2
        continue
    out.append(c)
    i += 1
data = json.loads("".join(out))
servers = data.get("mcp", {}).get("servers", None)
raise SystemExit(0 if (isinstance(servers, dict) and len(servers) > 0) else 1)
PY
        then
          _mcp_ok=1
        fi
      elif grep -q '"servers"' "$repo_root/opencode.jsonc"; then
        _mcp_ok=1
      fi
    fi
    if [ "$_mcp_ok" -eq 1 ]; then
      echo "OK $key"
    else
      if command -v python3 > /dev/null 2>&1; then
        echo "MISSING $key opencode.jsonc has no non-empty .mcp.servers block"
      else
        echo "MISSING $key opencode.jsonc has no .mcp.servers block (text check, python3 missing)"
      fi
      rc=1
    fi
  fi

  return "$rc"
}

project_start_marker_checks() {
  # $1 repo_root. Exit 1 when a marker is missing.
  local repo_root="$1"
  local rc=0
  local key
  while IFS= read -r key; do
    [ -n "$key" ] || continue
    local f="$repo_root/$PROJECT_START_MARKER_DIR/$key.ok"
    if [ -f "$f" ] && [ -s "$f" ]; then
      echo "OK $key"
    else
      echo "MISSING $key $PROJECT_START_MARKER_DIR/$key.ok"
      rc=1
    fi
  done < <(project_start_marker_keys)
  return "$rc"
}

project_start_hint() {
  echo "See docs/project-start.md section 1 (start signal and question catalogue)."
  echo "After completing an item: record evidence in docs/projekt-start/<key>.ok (date, reviewer, proof)."
  echo "If an item does not apply to this project (e.g. no MCP server), record the reason in docs/projekt-start/<key>-entfaellt.ok."
}
