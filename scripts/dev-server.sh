#!/usr/bin/env bash
# Build QuarryCraft2 and start a local Paper test server in ./run
# Usage: scripts/dev-server.sh [--no-build]
set -euo pipefail
cd "$(dirname "$0")/.."

PAPER_JAR=$(ls run/paper-*.jar 2>/dev/null | sort -V | tail -1 || true)
[ -n "$PAPER_JAR" ] || { echo "No run/paper-*.jar found. See docs/development.md"; exit 1; }

if [ "${1:-}" != "--no-build" ]; then
  command -v mvn >/dev/null || {
    echo "mvn not found. Install Maven 3.9+ (for example: sdk install maven)," >&2
    echo "or build the jar yourself and run: scripts/dev-server.sh --no-build" >&2
    exit 1
  }
  mvn -B -q package -DskipTests
fi

ls target/QuarryCraft2-*.jar >/dev/null 2>&1 || { echo "No jar in target/. Run mvn package first." >&2; exit 1; }

mkdir -p run/plugins
rm -f run/plugins/QuarryCraft2-*.jar
cp target/QuarryCraft2-*.jar run/plugins/

cd run
exec java -Xms2G -Xmx2G -jar "$(basename "$PAPER_JAR")" --nogui
