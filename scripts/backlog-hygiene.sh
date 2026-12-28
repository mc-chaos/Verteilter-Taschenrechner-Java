#!/bin/bash
# Linting: shellcheck scripts/backlog-hygiene.sh
# Formatting: shfmt -d scripts/backlog-hygiene.sh
# Testing: bash -n scripts/backlog-hygiene.sh; manual
# Frameworks: git, backlog, gh (optional)
#
# Small hygiene check for the backlog:
#   A - open tasks with status "In Progress" older than
#       BACKLOG_STALE_DAYS days (default 7, mtime of the task file).
#   B - open pull requests whose task is not "In Review" or "Done"
#       (only when gh is installed and authenticated).
#   C - open tasks without a milestone assignment, especially [epic] tasks.
#   D - more than one milestone with status "active".
#   E - active milestone whose [epic] task carries no
#       "Planning-Gate: PASS" marker (task text or comment).
#   F - open [epic] tasks without child tasks (no task names them as parent).
#
# Project-specific adaptation: done tasks are history (many predate the
# milestone frontmatter). Checks C and F therefore report only tasks that
# are not Done, and F recognises both "parent_task_id" (this project's
# backlog schema) and the template key "parent".
#
# Exit 0 by default, exit 1 with --strict on warnings.

set -euo pipefail

prefix="[backlog-hygiene]"
stale_days="${BACKLOG_STALE_DAYS:-7}"
strict=0
warnings=0

usage() {
  cat << 'EOF'
Usage: scripts/backlog-hygiene.sh [--strict]

Checks the backlog for stale "In Progress" tasks, open pull requests
without a matching task status, tasks without a milestone and more than
one active milestone.

Options:
  -h, --help  Show this help
  --strict    Warnings exit with 1 (default: exit 0)

Environment:
  BACKLOG_STALE_DAYS  Limit in days for "In Progress" tasks (default 7)
EOF
}

warn() {
  printf '%s WARN %s\n' "$prefix" "$*"
  warnings=$((warnings + 1))
}
info() { printf '%s INFO %s\n' "$prefix" "$*"; }
ok() { printf '%s OK %s\n' "$prefix" "$*"; }
skip() { printf '%s SKIP %s\n' "$prefix" "$*"; }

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

case "$stale_days" in
  '' | *[!0-9]*)
    printf '%s BACKLOG_STALE_DAYS must be an integer: %s\n' "$prefix" "$stale_days" >&2
    exit 2
    ;;
esac

script_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd -P)"
backlog_wrapper="$script_dir/backlog.sh"

# Like scripts/backlog.sh, the git root of the main checkout is the place of
# the backlog even when this script runs from a worktree.
if git rev-parse --git-dir > /dev/null 2>&1; then
  common_dir="$(git rev-parse --path-format=absolute --git-common-dir 2> /dev/null || true)"
  if [ -n "$common_dir" ]; then
    root="$(dirname "$common_dir")"
  else
    root="$(cd "$script_dir/.." && pwd -P)"
  fi
else
  root="$(cd "$script_dir/.." && pwd -P)"
fi

if [ ! -d "$root/backlog" ]; then
  info "no backlog/ in $root - pre-project exception, nothing to check"
  exit 0
fi

tasks_dir="$root/backlog/tasks"

file_mtime() {
  stat -c %Y "$1" 2> /dev/null || stat -f %m "$1"
}

# Reads a value from the YAML frontmatter of a task file (first section).
frontmatter_value() {
  local file="$1" key="$2" raw
  raw="$(awk -v key="$key" '
    NR == 1 && $0 != "---" { exit }
    NR == 1 { fm = 1; next }
    fm && $0 == "---" { exit }
    fm && index($0, key ":") == 1 {
      sub("^" key ":[[:space:]]*", "")
      print
      exit
    }
  ' "$file")"
  printf '%s' "$raw" | sed -e 's/^[[:space:]]*//' -e 's/[[:space:]]*$//' | tr -d "\"'"
}

# Names of active milestones from `backlog milestone list --plain`.
active_milestone_names() {
  awk '
    /^Active milestones/ { active = 1; next }
    active && /^[[:space:]]*$/ { next }
    active && /^[^[:space:]]/ { active = 0 }
    active && /\([0-9]+\/[0-9]+ done\)/ {
      line = $0
      sub(/^[[:space:]]*[^:]+:[[:space:]]*/, "", line)
      sub(/[[:space:]]*\([0-9]+\/[0-9]+ done\).*$/, "", line)
      print line
    }
  '
}

# Like active_milestone_names, but returns "ID<TAB>Name" per active
# milestone (e.g. "M1<TAB>Foundation").
active_milestone_entries() {
  awk '
    /^Active milestones/ { active = 1; next }
    active && /^[[:space:]]*$/ { next }
    active && /^[^[:space:]]/ { active = 0 }
    active && /\([0-9]+\/[0-9]+ done\)/ {
      line = $0
      sub(/^[[:space:]]*/, "", line)
      id = line
      sub(/:.*/, "", id)
      name = line
      sub(/^[^:]+:[[:space:]]*/, "", name)
      sub(/[[:space:]]*\([0-9]+\/[0-9]+ done\).*$/, "", name)
      printf "%s\t%s\n", id, name
    }
  '
}

# 0 (true) when the task is still open (status not Done).
is_open_task() {
  local file="$1" status
  status="$(frontmatter_value "$file" status | tr '[:upper:]' '[:lower:]')"
  case "$status" in
    done | cancelled | canceled) return 1 ;;
  esac
  return 0
}

# 0 (true) when the title marks an [epic] task.
is_epic() {
  case "$(printf '%s' "$1" | tr '[:upper:]' '[:lower:]')" in
    \[epic\]*) return 0 ;;
  esac
  return 1
}

# Task ID: frontmatter "id", otherwise the file name before " - ".
task_id_of() {
  local file="$1" id
  id="$(frontmatter_value "$file" id)"
  if [ -z "$id" ]; then
    id="$(basename "$file")"
    id="${id%% - *}"
  fi
  printf '%s' "$id" | tr '[:lower:]' '[:upper:]'
}

# Read the task prefix from backlog/config.yml (default "task").
task_prefix="task"
if [ -f "$root/backlog/config.yml" ]; then
  configured_prefix="$(sed -nE 's/^task_prefix:[[:space:]]*"?([A-Za-z]+)"?[[:space:]]*$/\1/p' "$root/backlog/config.yml" | head -n1 || true)"
  if [ -n "$configured_prefix" ]; then
    task_prefix="$configured_prefix"
  fi
fi

# --- Check A: stale "In Progress" tasks --------------------------------
if [ ! -d "$tasks_dir" ]; then
  skip "no backlog/tasks/ - check A skipped"
elif [ ! -x "$backlog_wrapper" ]; then
  skip "scripts/backlog.sh not executable - check A skipped"
else
  list_output="$("$backlog_wrapper" task list --plain --status "In Progress" 2> /dev/null || true)"
  in_progress_ids="$(printf '%s\n' "$list_output" | sed -nE 's/^[[:space:]]+([A-Za-z]+-[0-9]+(\.[0-9]+)?)[[:space:]]+-.*/\1/p')"
  if [ -z "$in_progress_ids" ]; then
    ok "no open tasks with status 'In Progress'"
  else
    now="$(date +%s)"
    found_stale=0
    while IFS= read -r task_id; do
      [ -n "$task_id" ] || continue
      lower_id="$(printf '%s' "$task_id" | tr '[:upper:]' '[:lower:]')"
      task_file="$(find "$tasks_dir" -maxdepth 1 -type f -iname "${lower_id} - *.md" -print -quit 2> /dev/null || true)"
      if [ -z "$task_file" ]; then
        warn "task $task_id is 'In Progress', but no file found under backlog/tasks/"
        continue
      fi
      mtime="$(file_mtime "$task_file")"
      age_days=$(((now - mtime) / 86400))
      if [ "$age_days" -gt "$stale_days" ]; then
        warn "task $task_id has been 'In Progress' for ${age_days} days (limit ${stale_days}): ${task_file#"$root/"}"
        found_stale=1
      fi
    done <<< "$in_progress_ids"
    if [ "$found_stale" -eq 0 ]; then
      ok "all 'In Progress' tasks are newer than ${stale_days} days"
    fi
  fi
fi

# --- Check B: open PRs without a matching task status ------------------
if ! command -v gh > /dev/null 2>&1; then
  skip "gh not installed - check B (open PRs) skipped"
elif ! gh auth status > /dev/null 2>&1; then
  skip "gh not logged in - check B (open PRs) skipped"
elif [ ! -x "$backlog_wrapper" ]; then
  skip "scripts/backlog.sh not executable - check B skipped"
else
  pr_list="$(gh pr list --json number,headRefName,title,url --jq '.[] | [.number, .headRefName, .title, .url] | @tsv' 2> /dev/null || true)"
  if [ -z "$pr_list" ]; then
    ok "no open pull requests"
  else
    checked=0
    while IFS=$'\t' read -r pr_number branch _title url; do
      [ -n "$branch" ] || continue
      if [[ "$branch" =~ ^M[0-9]+(\.[0-9]+)?/task-([0-9]+(\.[0-9]+)?)(-|$) ]]; then
        task_id="$(printf '%s-%s' "$task_prefix" "${BASH_REMATCH[2]}" | tr '[:lower:]' '[:upper:]')"
      else
        info "PR #${pr_number}: branch '${branch}' has no task ID - skipped"
        continue
      fi
      checked=$((checked + 1))
      status_raw="$("$backlog_wrapper" task view "$task_id" --plain 2> /dev/null | sed -nE 's/^Status:[[:space:]]*//p' | head -n1 || true)"
      status_text="$(printf '%s' "$status_raw" | sed -E 's/^[^[:alnum:]]+//')"
      status_lc="$(printf '%s' "$status_text" | tr '[:upper:]' '[:lower:]')"
      case "$status_lc" in
        "in review" | done) ;;
        *)
          if [ -z "$status_text" ]; then
            warn "PR #${pr_number} (${branch}) is open, task ${task_id} not found: ${url}"
          else
            warn "PR #${pr_number} (${branch}) is open, but task ${task_id} has status '${status_text}' instead of 'In Review'/'Done': ${url}"
          fi
          ;;
      esac
    done <<< "$pr_list"
    if [ "$checked" -eq 0 ]; then
      ok "no open PR with a task ID in its branch"
    fi
  fi
fi

# --- Check C: milestone assignment -------------------------------------
if [ ! -d "$tasks_dir" ]; then
  skip "no backlog/tasks/ - check C skipped"
else
  unassigned=0
  while IFS= read -r task_file; do
    [ -n "$task_file" ] || continue
    is_open_task "$task_file" || continue
    milestone="$(frontmatter_value "$task_file" milestone)"
    if [ -n "$milestone" ]; then
      continue
    fi
    title="$(frontmatter_value "$task_file" title)"
    case "$title" in
      \[epic\]* | \[Epic\]* | \[EPIC\]*)
        warn "epic without milestone: ${task_file#"$root/"}"
        ;;
      *)
        warn "task without milestone assignment: ${task_file#"$root/"}"
        ;;
    esac
    unassigned=$((unassigned + 1))
  done < <(find "$tasks_dir" -maxdepth 1 -type f -name '*.md' | sort)
  if [ "$unassigned" -eq 0 ]; then
    ok "all open tasks have a milestone assignment"
  fi
fi

# --- Check D: at most one active milestone -----------------------------
if [ ! -x "$backlog_wrapper" ]; then
  skip "scripts/backlog.sh not executable - check D skipped"
elif milestone_output="$("$backlog_wrapper" milestone list --plain 2> /dev/null)"; then
  if ! printf '%s\n' "$milestone_output" | grep -q '^Active milestones'; then
    skip "unknown milestone format - check D skipped"
  else
    active_names="$(printf '%s\n' "$milestone_output" | active_milestone_names)"
    active_count="$(printf '%s\n' "$active_names" | grep -c . || true)"
    if [ "$active_count" -gt 1 ]; then
      active_flat="$(printf '%s\n' "$active_names" | tr '\n' ' ')"
      warn "more than one active milestone (${active_count}): ${active_flat% }"
    elif [ "$active_count" -eq 1 ]; then
      ok "exactly one active milestone: $(printf '%s' "$active_names")"
    else
      ok "no active milestone"
    fi
  fi
else
  skip "milestone query failed - check D skipped"
fi

# --- Check E: Planning-Gate marker in the active milestone -------------
if [ ! -d "$tasks_dir" ]; then
  skip "no backlog/tasks/ - check E skipped"
elif [ ! -x "$backlog_wrapper" ]; then
  skip "scripts/backlog.sh not executable - check E skipped"
elif e_output="$("$backlog_wrapper" milestone list --plain 2> /dev/null)" &&
  printf '%s\n' "$e_output" | grep -q '^Active milestones'; then
  active_entries="$(printf '%s\n' "$e_output" | active_milestone_entries)"
  active_total="$(printf '%s\n' "$active_entries" | grep -c . || true)"
  if [ "$active_total" -eq 0 ]; then
    ok "no active milestone - planning gate not required"
  else
    while IFS=$'\t' read -r m_id m_name; do
      [ -n "$m_id" ] || continue
      epic_count=0
      gate_ok=0
      while IFS= read -r task_file; do
        [ -n "$task_file" ] || continue
        title="$(frontmatter_value "$task_file" title)"
        is_epic "$title" || continue
        milestone="$(frontmatter_value "$task_file" milestone)"
        [ -n "$milestone" ] || continue
        if [ "$milestone" != "$m_id" ] && [ "$milestone" != "$m_name" ]; then
          continue
        fi
        epic_count=$((epic_count + 1))
        if grep -q 'Planning-Gate: PASS' "$task_file"; then
          gate_ok=1
        fi
      done < <(find "$tasks_dir" -maxdepth 1 -type f -name '*.md' | sort)
      if [ "$epic_count" -eq 0 ]; then
        warn "active milestone ${m_id} has no [epic] task"
      elif [ "$gate_ok" -eq 0 ]; then
        warn "active milestone ${m_id}: no [epic] task with 'Planning-Gate: PASS'"
      else
        ok "Planning-Gate marker present for active milestone ${m_id}"
      fi
    done <<< "$active_entries"
  fi
else
  skip "milestone query failed - check E skipped"
fi

# --- Check F: [epic] tasks without child tasks -------------------------
if [ ! -d "$tasks_dir" ]; then
  skip "no backlog/tasks/ - check F skipped"
else
  declare -A has_children=()
  while IFS= read -r task_file; do
    [ -n "$task_file" ] || continue
    parent="$(frontmatter_value "$task_file" parent_task_id)"
    if [ -z "$parent" ]; then
      parent="$(frontmatter_value "$task_file" parent)"
    fi
    [ -n "$parent" ] || continue
    parent="$(printf '%s' "$parent" | tr '[:lower:]' '[:upper:]')"
    has_children["$parent"]=1
  done < <(find "$tasks_dir" -maxdepth 1 -type f -name '*.md' | sort)

  childless=0
  while IFS= read -r task_file; do
    [ -n "$task_file" ] || continue
    is_open_task "$task_file" || continue
    title="$(frontmatter_value "$task_file" title)"
    is_epic "$title" || continue
    epic_id="$(task_id_of "$task_file")"
    if [ -z "${has_children[$epic_id]:-}" ]; then
      warn "epic without child tasks: ${task_file#"$root/"}"
      childless=$((childless + 1))
    fi
  done < <(find "$tasks_dir" -maxdepth 1 -type f -name '*.md' | sort)
  if [ "$childless" -eq 0 ]; then
    ok "all open [epic] tasks have child tasks"
  fi
fi

# --- Result ------------------------------------------------------------
if [ "$warnings" -eq 0 ]; then
  ok "no findings"
  exit 0
fi

info "$warnings warning(s)"
if [ "$strict" -eq 1 ]; then
  exit 1
fi
exit 0
