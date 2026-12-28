#!/bin/bash
# Linting: shellcheck scripts/doctor.sh
# Testing: bash -n scripts/doctor.sh; manual
# Frameworks: git, jq, python3

set -uo pipefail

oks=0
failures=0
warnings=0
skipped=0

ok() {
  echo "[ok]   $1"
  oks=$((oks + 1))
}
na() {
  echo "[n/a]  $1"
  skipped=$((skipped + 1))
}
warn() {
  echo "[warn] $1"
  warnings=$((warnings + 1))
}
fail() {
  echo "[fail] $1"
  failures=$((failures + 1))
}

# Runs an advisory check script and translates its lines
# "[prefix] WARN|OK|SKIP|INFO text" into the doctor counters. The exit code
# of the script does not count - these checks are hints, not gates.
advisory() {
  local label="$1" script="$2" output line kind rest
  if [ ! -f "$script" ]; then
    na "$label: $script missing"
    return 0
  fi
  output="$(bash "$script" 2>&1 || true)"
  if [ -z "$output" ]; then
    na "$label: no output"
    return 0
  fi
  while IFS= read -r line; do
    [ -n "$line" ] || continue
    if [[ "$line" =~ ^\[[^]]+\]\ (WARN|OK|SKIP|INFO)\ (.*)$ ]]; then
      kind="${BASH_REMATCH[1]}"
      rest="${BASH_REMATCH[2]}"
      case "$kind" in
        WARN) warn "$label: $rest" ;;
        OK) ok "$label: $rest" ;;
        SKIP | INFO) na "$label: $rest" ;;
      esac
    else
      warn "$label: $line"
    fi
  done <<< "$output"
}

# Always work from the repository root so results do not depend on the
# directory the script was called from.
repo_root=""
if git rev-parse --git-dir >/dev/null 2>&1; then
  repo_root="$(git rev-parse --show-toplevel)"
  cd "$repo_root" || echo "[warn] Failed to change to repository root"
fi

echo "== Start probe =="

if [ -n "$repo_root" ]; then
  ok "Git repository ($repo_root)"
else
  fail "no Git repository"
fi

# Determine the actual hook path: core.hooksPath takes precedence over the
# default .git/hooks.
hooks_path=""
if [ -n "$repo_root" ]; then
  configured_hooks="$(git config --get core.hooksPath 2>/dev/null || true)"
  if [ -n "$configured_hooks" ]; then
    case "$configured_hooks" in
    /*) hooks_path="$configured_hooks" ;;
    *) hooks_path="$repo_root/$configured_hooks" ;;
    esac
    ok "core.hooksPath set ($configured_hooks)"
  else
    hooks_path="$(git rev-parse --git-path hooks)"
    case "$hooks_path" in
    /*) ;;
    *) hooks_path="$repo_root/$hooks_path" ;;
    esac
  fi
fi

# Derive expected hook types from the existing directories. This also
# checks the post hooks (post-checkout, post-merge).
expected_hooks=()
if [ -d .githooks/hooks ]; then
  for hook_dir in .githooks/hooks/*/; do
    [ -d "$hook_dir" ] || continue
    expected_hooks+=("$(basename "$hook_dir")")
  done
else
  warn ".githooks/hooks/ missing"
fi

echo "== Hooks =="

if [ -n "$hooks_path" ] && [ "${#expected_hooks[@]}" -gt 0 ]; then
  for hook in "${expected_hooks[@]}"; do
    hook_link="$hooks_path/$hook"
    if [ -e "$hook_link" ] || [ -L "$hook_link" ]; then
      ok "Hook ${hook} installed"
    else
      fail "Hook ${hook} missing (bash .githooks/autohook.sh install)"
    fi
  done

  for hook in "${expected_hooks[@]}"; do
    hook_link="$hooks_path/$hook"
    if [ -L "$hook_link" ]; then
      hook_target="$(readlink "$hook_link")"
      case "$hook_target" in
      /*) resolved_target="$hook_target" ;;
      *) resolved_target="$hooks_path/$hook_target" ;;
      esac
      if [ "$(basename "$hook_target")" != "autohook.sh" ]; then
        fail "Hook ${hook} does not point to autohook.sh (-> ${hook_target})"
      elif [ ! -e "$resolved_target" ]; then
        fail "Hook ${hook} points to a non-existent target (-> ${hook_target})"
      else
        ok "Hook ${hook} points to autohook.sh"
      fi
    elif [ -e "$hook_link" ]; then
      fail "Hook ${hook} is not a symlink to autohook.sh"
    fi
  done
elif [ "${#expected_hooks[@]}" -eq 0 ]; then
  warn "no hook types found under .githooks/hooks/"
fi

# All hook scripts must be executable.
if [ -d .githooks/hooks ]; then
  not_executable=0
  while IFS= read -r -d '' hook_script; do
    if [ ! -x "$hook_script" ]; then
      fail "Hook script not executable: $hook_script"
      not_executable=1
    fi
  done < <(find .githooks/hooks -type f -print0)
  if [ "$not_executable" -eq 0 ]; then
    ok "all hook scripts executable"
  fi
fi

echo "== Java =="

# Check the Java environment.
if command -v java >/dev/null 2>&1; then
  ok "java available ($(java -version 2>&1 | head -n1))"
else
  warn "java not on PATH"
fi

if command -v javac >/dev/null 2>&1; then
  ok "javac available"
else
  warn "javac not on PATH"
fi

if [ -f ./mvnw ]; then
  if [ -x ./mvnw ]; then
    ok "mvnw executable"
  else
    warn "mvnw present but not executable"
  fi
else
  na "mvnw: not present"
fi

echo "== Version source =="

# Language-neutral: the first available source wins, analogous to
# .githooks/hooks/pre-push/020-tag-version-consistency.
version_source=""
if [ -f package.json ]; then
  version_source="package.json (.version)"
elif [ -f VERSION ]; then
  version_source="VERSION"
fi

if [ -n "$version_source" ]; then
  ok "Version source: $version_source"
else
  warn "no version source (package.json or VERSION) – SemVer requirement: create one"
fi

echo "== Branch pattern =="

if [ ! -d backlog ]; then
  na "Branch pattern: backlog/ missing (pre-project)"
elif [ "${BRANCH_CHECK:-}" = "off" ]; then
  ok "Branch pattern: BRANCH_CHECK=off"
else
  if [ -n "${BRANCH_PATTERN:-}" ]; then
    branch_pattern="$BRANCH_PATTERN"
  else
    branch_pattern='^(M[0-9]+(\.[0-9]+)?/task-[0-9]+(\.[0-9]+)?(-[a-z0-9-]+)?|backlog/[0-9]{4}-[0-9]{2}-[0-9]{2})$'
  fi
  current_branch=""
  if [ -n "$repo_root" ]; then
    current_branch="$(git symbolic-ref --short HEAD 2>/dev/null || true)"
  fi
  if [ -z "$current_branch" ]; then
    warn "Branch pattern: current branch not determinable (Detached HEAD?)"
  elif [ "$current_branch" = "main" ]; then
    na "Branch pattern: '$current_branch' is protected and not checked"
  elif [[ "$current_branch" =~ $branch_pattern ]]; then
    ok "Branch pattern: '$current_branch' matches the pattern"
  else
    warn "Branch pattern: '$current_branch' does not match '$branch_pattern' (Overrides: BRANCH_PATTERN, BRANCH_CHECK=off)"
  fi
fi

echo "== Files =="

if [ ! -f skills-lock.json ]; then
  warn "skills-lock.json missing"
elif command -v jq >/dev/null 2>&1; then
  if jq empty skills-lock.json >/dev/null 2>&1; then
    ok "skills-lock.json valid"
  else
    fail "skills-lock.json invalid"
  fi
elif command -v python3 >/dev/null 2>&1; then
  if python3 -m json.tool skills-lock.json >/dev/null 2>&1; then
    ok "skills-lock.json valid"
  else
    fail "skills-lock.json invalid"
  fi
else
  warn "skills-lock.json not checkable (jq and python3 missing)"
fi

# Local lockfile entries (skillPathScope "project") must point to an existing
# file. Entries with scope "upstream" refer to the upstream repository and are
# not checked here.
if [ -f skills-lock.json ] && command -v jq >/dev/null 2>&1; then
  local_paths=$(jq -r '.skills // {} | to_entries[] | select(.value.skillPathScope == "project") | .value.skillPath' skills-lock.json 2>/dev/null || true)
  if [ -z "$local_paths" ]; then
    na "skills-lock.json: no local entries"
  else
    missing_paths=""
    while IFS= read -r skill_path; do
      [ -n "$skill_path" ] || continue
      [ -f "$skill_path" ] || missing_paths="${missing_paths}${missing_paths:+, }${skill_path}"
    done <<<"$local_paths"
    if [ -n "$missing_paths" ]; then
      warn "skills-lock.json: local entries without file: $missing_paths"
    else
      ok "skills-lock.json: local entries present"
    fi
  fi
fi

# The project configuration must contain the native permission array for the
# orchestrator under agents.orchestrator.permissions. Without it the agent falls
# back to the default rule, which permits every uncovered action. opencode.jsonc
# is JSONC, so string-aware comment stripping runs before parsing. If python3 is
# missing, a rough text check is used as a fallback.
if [ ! -f opencode.jsonc ]; then
  fail "opencode.jsonc missing"
elif command -v python3 >/dev/null 2>&1; then
  if python3 -c 'import json,sys
src = open("opencode.jsonc", encoding="utf-8").read()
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
perm = json.loads("".join(out)).get("agents", {}).get("orchestrator", {}).get("permissions")
sys.exit(0 if isinstance(perm, list) and len(perm) > 0 else 1)' >/dev/null 2>&1; then
    ok "opencode.jsonc: agents.orchestrator.permissions present"
  else
    fail "opencode.jsonc: agents.orchestrator.permissions missing or not a non-empty list"
  fi
elif grep -q '"orchestrator"' opencode.jsonc && grep -q '"permissions"' opencode.jsonc; then
  ok "opencode.jsonc: agents.orchestrator.permissions present (text check)"
else
  fail "opencode.jsonc: agents.orchestrator.permissions missing"
fi

if [ -n "$repo_root" ]; then
  worktree_count=$(git worktree list | wc -l)
  if [ "$worktree_count" -gt 1 ]; then
    ok "Worktrees: $((worktree_count - 1)) additional"
  else
    ok "no additional worktrees"
  fi
fi

if [ -d backlog ]; then
  ok "Backlog initialized"
else
  warn "Backlog not initialized (run backlog init)"
fi

echo "== Skill review =="

advisory "Skill review" scripts/skills-review-check.sh

echo "== Documentation links =="

advisory "Documentation" scripts/check-docs.sh

echo "== Backlog in worktrees =="

# Report linked worktrees with non-empty backlog/ status (warning only).
if [ -n "$repo_root" ]; then
  worktree_paths=()
  while IFS= read -r line; do
    case "$line" in
      "worktree "*)
        worktree_paths+=("${line#worktree }")
        ;;
    esac
  done < <(git worktree list --porcelain)

  found_dirty=0
  for wt in "${worktree_paths[@]}"; do
    [ -d "$wt" ] || continue
    # Skip the main checkout.
    wt_git_dir="$(git -C "$wt" rev-parse --path-format=absolute --git-dir 2>/dev/null || true)"
    wt_common_dir="$(git -C "$wt" rev-parse --path-format=absolute --git-common-dir 2>/dev/null || true)"
    if [ -n "$wt_git_dir" ] && [ -n "$wt_common_dir" ]; then
      wt_git_abs="$(cd "$wt_git_dir" && pwd -P)"
      wt_common_abs="$(cd "$wt_common_dir" && pwd -P)"
      if [ "$wt_git_abs" = "$wt_common_abs" ]; then
        continue
      fi
    fi
    dirty="$(git -C "$wt" status --porcelain -- backlog 2>/dev/null || true)"
    if [ -n "$dirty" ]; then
      warn "Backlog changes in worktree: $wt (use scripts/backlog.sh)"
      found_dirty=1
    fi
  done
  if [ "$found_dirty" -eq 0 ]; then
    na "no backlog changes in linked worktrees"
  fi
else
  na "Backlog in worktrees: no Git repository"
fi

echo "== Backlog hygiene =="

# Include the hygiene check when present. Its warnings count as warnings,
# not hard errors - the check is a hint, not a gate.
hygiene_script="scripts/backlog-hygiene.sh"
if [ ! -f "$hygiene_script" ]; then
  na "Backlog hygiene: $hygiene_script missing"
else
  hygiene_output="$(bash "$hygiene_script" 2>&1 || true)"
  if [ -z "$hygiene_output" ]; then
    na "Backlog hygiene: no output"
  else
    while IFS= read -r line; do
      [ -n "$line" ] || continue
      case "$line" in
        "[backlog-hygiene] WARN "*)
          warn "Backlog hygiene: ${line#"[backlog-hygiene] WARN "}"
          ;;
        "[backlog-hygiene] OK "*)
          ok "Backlog hygiene: ${line#"[backlog-hygiene] OK "}"
          ;;
        "[backlog-hygiene] SKIP "*)
          na "Backlog hygiene: ${line#"[backlog-hygiene] SKIP "}"
          ;;
        "[backlog-hygiene] INFO "*)
          na "Backlog hygiene: ${line#"[backlog-hygiene] INFO "}"
          ;;
        *)
          warn "Backlog hygiene: $line"
          ;;
      esac
    done <<< "$hygiene_output"
  fi
fi

echo "== Project start =="

lib_path="scripts/lib/project-start-checks.sh"
if [ -f "$lib_path" ]; then
  # shellcheck source=scripts/lib/project-start-checks.sh
  . "$lib_path"
  if [ ! -d backlog ]; then
    na "Project start not begun yet (backlog/ missing)"
  elif [ ! -d docs/projekt-start ]; then
    na "Project start: docs/projekt-start/ absent (project predates the marker check)"
  else
    while IFS= read -r line; do
      [ -n "$line" ] || continue
      case "$line" in
        "OK "*"(waived:"*)
          na "Project start: $line"
          ;;
        "OK "*)
          ok "Project start: ${line#OK }"
          ;;
        "MISSING "*)
          fail "Project start: ${line#MISSING } (see docs/project-start.md)"
          ;;
        *)
          warn "Project start: $line"
          ;;
      esac
    done < <(project_start_direct_checks "$repo_root")
    while IFS= read -r line; do
      [ -n "$line" ] || continue
      case "$line" in
        "OK "*)
          ok "Project start: ${line#OK }"
          ;;
        "MISSING "*)
          fail "Project start: ${line#MISSING } (see docs/project-start.md)"
          ;;
        *)
          warn "Project start: $line"
          ;;
      esac
    done < <(project_start_marker_checks "$repo_root")
  fi
else
  warn "scripts/lib/project-start-checks.sh missing"
fi

echo "== Result: ${oks} ok, ${warnings} warnings, ${failures} errors, ${skipped} not applicable =="
if [ "$failures" -ne 0 ]; then
  exit 1
fi
exit 0
