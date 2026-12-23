#!/bin/sh
set -eu
cd "$(dirname "$0")"
if ! command -v java >/dev/null || ! command -v javac >/dev/null; then
    echo "Install JDK 25 and add java and javac to PATH. No new JAR exported." >&2
    exit 1
fi
exec java build-tools/Launcher.java "$@"
