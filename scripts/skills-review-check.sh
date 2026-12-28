#!/bin/bash
# Linting: shellcheck scripts/skills-review-check.sh
# Formatting: shfmt -d scripts/skills-review-check.sh
# Testing: bash -n scripts/skills-review-check.sh; manual
# Frameworks: jq (or python3)
#
# Compares skills-lock.json with the review register docs/skills-review.md:
#   - skill is in the lock file but not in the register
#   - hash differs (register shows the first 12 characters) -> new review
#   - status "rejected" -> warning
#
# Behavior while the register does not exist yet (TASK-150 creates it):
# prints an info line and exits 0, even with --strict. This keeps the
# advisory check from failing the gate before the register is introduced.
# With --strict warnings exit with 1; by default the exit code stays 0.

set -euo pipefail

prefix="[skills-review]"
strict=0
warnings=0

usage() {
  cat << 'EOF'
Usage: scripts/skills-review-check.sh [--strict]

Compares skills-lock.json with docs/skills-review.md.

Options:
  -h, --help  Show this help
  --strict    Warnings exit with 1 (default: exit 0)
EOF
}

warn() {
  printf '%s WARN %s\n' "$prefix" "$*"
  warnings=$((warnings + 1))
}
info() { printf '%s INFO %s\n' "$prefix" "$*"; }
ok() { printf '%s OK %s\n' "$prefix" "$*"; }

while [ "$#" -gt 0 ]; do
  case "$1" in
    -h | --help)
      usage
      exit 0
      ;;
    --strict) strict=1 ;;
    *)
      printf '%s unknown option: %s\n' "$prefix" "$1" >&2
      usage >&2
      exit 2
      ;;
  esac
  shift
done

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
if git rev-parse --git-dir > /dev/null 2>&1; then
  root="$(git rev-parse --show-toplevel)"
else
  root="$(cd "$script_dir/.." && pwd -P)"
fi

lock="$root/skills-lock.json"
register="$root/docs/skills-review.md"

# Without a register there is nothing to compare - deliberately exit 0,
# also with --strict.
if [ ! -f "$register" ]; then
  info "no register $register - nothing to check"
  exit 0
fi

if [ ! -f "$lock" ]; then
  warn "skills-lock.json missing ($lock)"
  if [ "$strict" -eq 1 ]; then
    exit 1
  fi
  exit 0
fi

if ! command -v jq > /dev/null 2>&1 && ! command -v python3 > /dev/null 2>&1; then
  warn "neither jq nor python3 available - cannot read the lock file"
  if [ "$strict" -eq 1 ]; then
    exit 1
  fi
  exit 0
fi

# Prints "name<TAB>computedHash" per skill (hash may be empty).
lock_entries() {
  if command -v jq > /dev/null 2>&1; then
    jq -r '.skills // {} | to_entries[] | [.key, (.value.computedHash // "")] | @tsv' "$1"
  else
    python3 - "$1" << 'PY'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as handle:
    skills = json.load(handle).get("skills") or {}
for name, entry in skills.items():
    print(f"{name}\t{entry.get('computedHash') or ''}")
PY
  fi
}

# Prints "name<TAB>hash<TAB>status" per table row of the register.
register_entries() {
  awk -F'|' '
    /^\|[[:space:]]*`/ {
      name = $2
      hash = $5
      status = $6
      gsub(/^[[:space:]]+|[[:space:]]+$/, "", name)
      gsub(/^[[:space:]]+|[[:space:]]+$/, "", hash)
      gsub(/^[[:space:]]+|[[:space:]]+$/, "", status)
      gsub(/`/, "", name)
      gsub(/`/, "", hash)
      printf "%s\t%s\t%s\n", name, hash, status
    }
  ' "$1"
}

declare -A reg_hash=()
declare -A reg_status=()
while IFS=$'\t' read -r name hash status; do
  [ -n "$name" ] || continue
  reg_hash["$name"]="$hash"
  reg_status["$name"]="$status"
done < <(register_entries "$register")

checked=0
missing=0
mismatched=0
rejected=0

while IFS=$'\t' read -r name lock_hash; do
  [ -n "$name" ] || continue
  checked=$((checked + 1))

  if [ -z "${reg_hash[$name]+x}" ]; then
    warn "skill '$name' is in the lock file but not in the register"
    missing=$((missing + 1))
    continue
  fi

  if [ -n "$lock_hash" ]; then
    lock_prefix="${lock_hash:0:12}"
    register_hash="${reg_hash[$name]}"
    if [ "$register_hash" = "—" ] || [ -z "$register_hash" ]; then
      warn "skill '$name': register has no hash, lock file has ${lock_prefix} - record the review"
      mismatched=$((mismatched + 1))
    elif [ "$register_hash" != "$lock_prefix" ]; then
      warn "skill '$name': hash differs (register ${register_hash}, lock file ${lock_prefix}) - new review required"
      mismatched=$((mismatched + 1))
    fi
  fi

  if [ "${reg_status[$name]}" = "rejected" ] || [ "${reg_status[$name]}" = "abgelehnt" ]; then
    warn "skill '$name' is rejected - do not use it"
    rejected=$((rejected + 1))
  fi
done < <(lock_entries "$lock")

if [ "$warnings" -eq 0 ]; then
  ok "all ${checked} lock file skills are consistent in the register"
else
  info "${checked} checked, ${missing} without register entry, ${mismatched} with differing hash, ${rejected} rejected"
fi

if [ "$strict" -eq 1 ] && [ "$warnings" -gt 0 ]; then
  exit 1
fi
exit 0
