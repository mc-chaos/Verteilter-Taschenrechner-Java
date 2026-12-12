#!/usr/bin/env bash
set -euo pipefail

# Usage: scripts/build-jlink-runtime.sh [MODULE_OR_JAR]
#   MODULE_OR_JAR  Either a module name (backend|frontend, default: backend)
#                  or a path to a jar file. The jlink runtime and copied
#                  libraries are written next to the jar.
#
# The Fedora JDK 25.0.5.1 has no jmods and its jlink rejects the modified java.security.
# Use the portable JDK 25.0.4 which ships jmods and an unmodified security config.
# Any JDK 25 with jmods works; override with JDK_HOME=/path/to/jdk25.
JDK_HOME="${JDK_HOME:-/tmp/opencode/portable-jdk}"
JDK_TAR="${JDK_TAR:-/usr/lib/jvm/java-25-openjdk-25.0.4.0.7-2.0.fc43.portable.jdk.x86_64.tar.xz}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

MODULE_OR_JAR="${1:-backend}"

if [ ! -f "$ROOT_DIR/VERSION" ]; then
    echo "ERROR: VERSION file not found at $ROOT_DIR/VERSION" >&2
    exit 1
fi
VERSION="$(head -n 1 "$ROOT_DIR/VERSION")"
VERSION="${VERSION#"${VERSION%%[![:space:]]*}"}"
VERSION="${VERSION%"${VERSION##*[![:space:]]}"}"
if [ -z "$VERSION" ]; then
    echo "ERROR: VERSION file is empty ($ROOT_DIR/VERSION)" >&2
    exit 1
fi

case "$MODULE_OR_JAR" in
    *.jar)
        JAR="$MODULE_OR_JAR"
        ;;
    */*)
        JAR="$MODULE_OR_JAR"
        ;;
    *)
        JAR="$ROOT_DIR/$MODULE_OR_JAR/target/$MODULE_OR_JAR-$VERSION.jar"
        ;;
esac

OUT_DIR="$(dirname "$JAR")"

./mvnw -B --no-transfer-progress -q package -DskipTests

./mvnw -B --no-transfer-progress -q dependency:resolve

jdeps --ignore-missing-deps --print-module-deps "$JAR" || true

# Final module set proven by the spike.
MODULES="java.base,java.compiler,java.datatransfer,java.xml,java.prefs,java.desktop,java.instrument,java.logging,java.management,java.security.sasl,java.naming,java.net.http,java.scripting,java.security.jgss,java.transaction.xa,java.sql,jdk.crypto.ec,jdk.jfr,jdk.localedata,jdk.unsupported"

PORTABLE_TAR="$JDK_TAR"
if [ ! -x "$JDK_HOME/bin/jlink" ]; then
    mkdir -p "$JDK_HOME"
    tar -xf "$PORTABLE_TAR" -C "$JDK_HOME" --strip-components=1
fi
JLINK="$JDK_HOME/bin/jlink"

rm -rf "$OUT_DIR/runtime"
"$JLINK" --add-modules "$MODULES" --strip-debug --no-man-pages --no-header-files --compress=2 --output "$OUT_DIR/runtime"

mkdir -p "$OUT_DIR/lib64"
for f in /lib64/ld-linux-x86-64.so.2 /lib64/libasound.so.2 /lib64/libc.so.6 /lib64/libm.so.6 /lib64/libX11.so.6 /lib64/libXau.so.6 /lib64/libxcb.so.1 /lib64/libXext.so.6 /lib64/libXi.so.6 /lib64/libXrender.so.1 /lib64/libXtst.so.6; do
    if [ -e "$f" ]; then
        cp -aL "$f" "$OUT_DIR/lib64/$(basename "$f")"
    else
        echo "WARNING: missing host library $f (skipped)" >&2
    fi
done

rm -rf "$OUT_DIR/crypto-policies"
if [ -d /etc/crypto-policies ]; then
    cp -a /etc/crypto-policies "$OUT_DIR/crypto-policies"
else
    echo "WARNING: /etc/crypto-policies not found (skipped)" >&2
fi
