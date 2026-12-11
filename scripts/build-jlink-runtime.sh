#!/usr/bin/env bash
set -euo pipefail

# The Fedora JDK 25.0.5.1 has no jmods and its jlink rejects the modified java.security.
# Use the portable JDK 25.0.4 which ships jmods and an unmodified security config.
# Any JDK 25 with jmods works; override with JDK_HOME=/path/to/jdk25.
JDK_HOME="${JDK_HOME:-/tmp/opencode/portable-jdk}"
JDK_TAR="${JDK_TAR:-/usr/lib/jvm/java-25-openjdk-25.0.4.0.7-2.0.fc43.portable.jdk.x86_64.tar.xz}"

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

./mvnw -B --no-transfer-progress -q package -DskipTests

JAR="target/distributed-calculator-0.1.0.jar"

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

rm -rf target/runtime
"$JLINK" --add-modules "$MODULES" --strip-debug --no-man-pages --no-header-files --compress=2 --output target/runtime

mkdir -p target/lib64
for f in /lib64/ld-linux-x86-64.so.2 /lib64/libasound.so.2 /lib64/libc.so.6 /lib64/libm.so.6 /lib64/libX11.so.6 /lib64/libXau.so.6 /lib64/libxcb.so.1 /lib64/libXext.so.6 /lib64/libXi.so.6 /lib64/libXrender.so.1 /lib64/libXtst.so.6; do
    cp -aL "$f" "target/lib64/$(basename "$f")"
done

rm -rf target/crypto-policies
cp -a /etc/crypto-policies target/crypto-policies
