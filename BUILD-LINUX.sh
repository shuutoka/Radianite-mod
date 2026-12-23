#!/bin/sh
set -eu
cd "$(dirname "$0")"
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then PATH="$JAVA_HOME/bin:$PATH"; export PATH; fi
if ! command -v java >/dev/null || ! command -v javac >/dev/null; then
    echo "BUILD FAILED: Install the required JDK and add java and javac to PATH. No new JAR exported." >&2
    exit 1
fi
if [ ! -f build-tools/Launcher.java ]; then echo "BUILD FAILED: Extract the entire ZIP."; exit 1; fi
exec java build-tools/Launcher.java "$@"
