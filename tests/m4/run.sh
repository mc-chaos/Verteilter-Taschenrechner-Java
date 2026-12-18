#!/usr/bin/env bash
# M4 API, migration, read-rule and retention tests (TASK-34.7.10.1).
#
# Compiles the harness under tests/m4/src against the frontend and backend
# classes and runs it. The harness boots the frontend application on a random
# port against an in-memory H2 database, serves a local JWKS with a generated
# RSA key and drives the real HTTP API. Migration and retention checks run
# against their own in-memory H2 databases.
#
# All generated files live under tmp/m4 (gitignored).
set -u

WT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd -P)"
OUT="$WT_ROOT/tmp/m4"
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
mapfile -t SOURCES < <(find "$WT_ROOT/tests/m4/src" -name '*.java' | sort)
javac -cp "$CP" -d "$CLASSES" "${SOURCES[@]}"
rc=$?
echo "javac exit=$rc"
[ $rc -ne 0 ] && exit $rc

echo "== run harness =="
java -cp "$CP:$CLASSES" m4.Main
rc=$?
echo "harness exit=$rc"
exit $rc
