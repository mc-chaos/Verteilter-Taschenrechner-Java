#!/usr/bin/env bash
# clean-tmp.sh — safely remove orphaned scratch content.
#
# Deletes entries in scratch directories whose modification time is older
# than a threshold. By default only a preview is shown (dry-run); deletion
# happens only with --apply.
#
# Usage (from the project root):
#   scripts/clean-tmp.sh                      # Dry-run on the default targets
#   scripts/clean-tmp.sh --apply              # Actually delete candidates
#   scripts/clean-tmp.sh --dir <path> ...     # Custom targets instead of the default list
#   scripts/clean-tmp.sh --older-than <min>   # Age threshold in minutes (default 60)
#
# Default targets:
#   <workspace>/tmp/
#   <workspace>/_tpl_Project/.tmp/
#   <workspace>/_tpl_Project/tmp/
#
# Safety rules:
#   - never delete the target directory itself, only entries inside it,
#   - never touch anything outside the targets,
#   - never delete with a wildcard: first build and print the candidate list,
#     then delete by explicit path,
#   - delete files with 'rm', directories with 'rm -r',
#   - skip symbolic links entirely and report them as skipped,
#   - never delete paths tracked by git (checked with
#     'git ls-files --error-unmatch' from the repo root),
#   - never pipe git commands into another command (no pipes),
#   - .opencode/, .agents/, scripts/, worktrees/ and the workspace root are
#     never touched,
#   - gate evidence directories (judge/, validator/) are never proposed as
#     deletion candidates and are never used as targets: their logs are the
#     proof of a gate run and stay until the task is closed.

set -euo pipefail

die() {
  echo "ERROR: $*" >&2
  exit 1
}

usage() {
  cat <<'EOF'
Usage (from the project root):
  scripts/clean-tmp.sh                      # Dry-run on the default targets
  scripts/clean-tmp.sh --apply              # Actually delete candidates
  scripts/clean-tmp.sh --dir <path> ...     # Custom targets instead of the default list
  scripts/clean-tmp.sh --older-than <min>   # Age threshold in minutes (default 60)
EOF
}

# Working directory of the script (resolved so symlinks do not fool it).
script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
workspace="$(cd "$script_dir/.." && pwd -P)"

# Protected directories directly under the workspace root. These, the
# workspace root itself and the filesystem root are never touched.
protected_names=(.opencode .agents scripts worktrees)

# Gate evidence directories. Their logs (tmp/judge/, tmp/validator/) prove a
# gate run and must survive until the task is closed, so entries with these
# names are never candidates and such directories are never targets. The
# check is by name below every target, not only below tmp/.
gate_evidence_names=(judge validator)

apply=0
older_minutes=60
dirs=()

while [ $# -gt 0 ]; do
  case "$1" in
    --dir)
      [ $# -ge 2 ] || die "Option --dir expects a path."
      dirs+=("$2")
      shift 2
      ;;
    --older-than)
      [ $# -ge 2 ] || die "Option --older-than expects a number (minutes)."
      older_minutes="$2"
      shift 2
      ;;
    --apply)
      apply=1
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      die "Unknown option: $1. Allowed: --dir <path>, --older-than <min>, --apply."
      ;;
  esac
done

if ! [[ "$older_minutes" =~ ^[0-9]+$ ]]; then
  die "--older-than must be a non-negative integer: '$older_minutes'."
fi

# Without explicit targets the three scratch directories of the workspace apply.
if [ ${#dirs[@]} -eq 0 ]; then
  dirs=("$workspace/tmp" "$workspace/_tpl_Project/.tmp" "$workspace/_tpl_Project/tmp")
fi

# Make a path absolute (without resolving symbolic links).
abs_path() {
  local p="$1"
  p="${p%/}"
  [ -n "$p" ] || p="/"
  case "$p" in
    /*) printf '%s\n' "$p" ;;
    *)  printf '%s/%s\n' "$PWD" "$p" ;;
  esac
}

# 0 (true) if the target path is protected and must never be touched.
is_protected() {
  local abs="$1" name p
  [ "$abs" = "/" ] && return 0
  [ "$abs" = "$workspace" ] && return 0
  for name in "${protected_names[@]}"; do
    p="$workspace/$name"
    if [ "$abs" = "$p" ] || [[ "$abs" == "$p"/* ]]; then
      return 0
    fi
  done
  return 1
}

# 0 (true) if the last path component names a gate evidence directory.
is_gate_evidence() {
  local name="${1##*/}" n
  for n in "${gate_evidence_names[@]}"; do
    [ "$name" = "$n" ] && return 0
  done
  return 1
}

# 0 (true) if <rel> (relative to the repo root) is tracked by git.
# ":(literal)" prevents wildcard characters in file names from being
# interpreted as globs, so a tracked file is never missed.
is_tracked() {
  local root="$1" rel="$2"
  git -C "$root" ls-files --error-unmatch -- ':(literal)'"$rel" > /dev/null 2>&1
}

# Size of an entry in bytes (file: stat; directory: du, recursively).
entry_size() {
  local p="$1" line
  if [ -f "$p" ]; then
    stat -c %s -- "$p"
  else
    line="$(du -sb -- "$p" 2>/dev/null)"
    printf '%s\n' "${line%%$'\t'*}"
  fi
}

now="$(date +%s)"
cutoff=$(( now - older_minutes * 60 ))

candidates=()
total_size=0

# For deletion, re-check the type at deletion time: directories with
# 'rm -r', everything else (files) with 'rm' — never across a symbolic link.
delete_one() {
  local p="$1"
  if [ -d "$p" ] && [ ! -L "$p" ]; then
    rm -r -- "$p"
  else
    rm -- "$p"
  fi
}

shopt -s nullglob dotglob

for target in "${dirs[@]}"; do
  target_abs="$(abs_path "$target")"

  # A symbolic link as target is never followed.
  if [ -L "$target_abs" ]; then
    continue
  fi
  # Not present or not a directory: skip silently.
  if [ ! -d "$target_abs" ]; then
    continue
  fi

  target_abs="$(cd "$target_abs" && pwd -P)"
  if is_protected "$target_abs"; then
    die "Protected directory is not touched: $target_abs"
  fi
  if is_gate_evidence "$target_abs"; then
    die "Gate evidence directory is not touched: $target_abs"
  fi

  # Determine the repo root if the target lies in a Git repository.
  git_root=""
  if git_root="$(git -C "$target_abs" rev-parse --show-toplevel 2>/dev/null)"; then
    :
  else
    git_root=""
  fi

  for entry in "$target_abs"/*; do
    # Skip symbolic links entirely: never follow them, never remove the
    # link target.
    if [ -L "$entry" ]; then
      echo "Skipped (symbolic link): $entry"
      continue
    fi

    # Gate evidence is never a candidate, even when it is old: the logs are
    # the proof of a gate run and are removed only with the task.
    if is_gate_evidence "$entry"; then
      echo "Skipped (gate evidence): $entry"
      continue
    fi

    if [ -f "$entry" ]; then
      typ="File"
    elif [ -d "$entry" ]; then
      typ="Directory"
    else
      echo "Skipped (other type): $entry"
      continue
    fi

    # Too young? Then not a candidate.
    mtime="$(stat -c %Y -- "$entry")"
    if [ "$mtime" -ge "$cutoff" ]; then
      continue
    fi

    # Tracked by git? Then never delete.
    if [ -n "$git_root" ] && [[ "$entry" == "$git_root"/* ]]; then
      rel="${entry#"$git_root"/}"
      if is_tracked "$git_root" "$rel"; then
        echo "Skipped (git-tracked): $entry"
        continue
      fi
    fi

    age_min=$(( (now - mtime) / 60 ))
    size="$(entry_size "$entry")"
    total_size=$(( total_size + size ))
    candidates+=("$entry")
    printf 'Candidate: %s %s — %s B, %s minutes old\n' "$typ" "$entry" "$size" "$age_min"
  done
done

printf 'Summary: %d candidate(s), %d B in total.\n' "${#candidates[@]}" "$total_size"

if [ "$apply" -eq 1 ]; then
  failed=0
  deleted=0
  freed=0
  for entry in "${candidates[@]}"; do
    size="$(entry_size "$entry")"
    if [ -d "$entry" ] && [ ! -L "$entry" ]; then
      typ="Directory"
    else
      typ="File"
    fi
    if delete_one "$entry"; then
      deleted=$(( deleted + 1 ))
      freed=$(( freed + size ))
      printf 'Deleted (%s): %s\n' "$typ" "$entry"
    else
      failed=$(( failed + 1 ))
      echo "ERROR: deletion failed: $entry" >&2
    fi
  done
  printf 'Summary: %d deleted, %d B freed, %d failed.\n' \
    "$deleted" "$freed" "$failed"
  [ "$failed" -eq 0 ] || exit 1
fi