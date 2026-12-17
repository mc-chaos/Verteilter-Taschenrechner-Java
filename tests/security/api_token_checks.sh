#!/usr/bin/env bash
# API token checks for TASK-34.7.10.3 (API-2 expired token, API-6 missing
# token). Compiles the shared m4 harness and the security main against the
# frontend classes and runs it; no running stack is needed.
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
OUT="$WT_ROOT/tmp/security"
CP_FILE="$OUT/cp.txt"
CLASSES="$OUT/classes"
mkdir -p "$OUT" "$CLASSES"

cd "$WT_ROOT" || exit 1

echo "== build classpath =="
./mvnw -o -q -pl frontend dependency:build-classpath \
    -Dmdep.outputFile="$CP_FILE" -Dmdep.includeScope=runtime
rc=$?
echo "mvnw dependency:build-classpath exit=$rc"
[ $rc -ne 0 ] && exit $rc

CP="$(cat "$CP_FILE"):$WT_ROOT/frontend/target/classes:$WT_ROOT/backend/target/classes"

echo "== compile harness =="
mapfile -t SOURCES < <(find "$WT_ROOT/tests/m4/src" "$WT_ROOT/tests/security/src" -name '*.java' | sort)
javac -cp "$CP" -d "$CLASSES" "${SOURCES[@]}"
rc=$?
echo "javac exit=$rc"
[ $rc -ne 0 ] && exit $rc

echo "== run API token checks =="
java -cp "$CP:$CLASSES" m4.SecurityTokenChecks
rc=$?
echo "API token checks exit=$rc"
exit $rc
