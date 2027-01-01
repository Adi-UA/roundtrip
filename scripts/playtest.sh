#!/usr/bin/env bash
set -euo pipefail

# Launches a live Minecraft 1.21.1 client for playtesting Roundtrip.
# Usage: ./scripts/playtest.sh [fabric|neoforge|forge]

LOADER="${1:-fabric}"
case "$LOADER" in
  fabric|neoforge|forge) ;;
  *)
    echo "Usage: $0 [fabric|neoforge|forge]" >&2
    exit 1
    ;;
esac

cd "$(dirname "$0")/.."

if [[ -z "${JAVA_HOME:-}" && -d "/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home" ]]; then
  export JAVA_HOME="/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home"
fi

echo "Launching Roundtrip on ${LOADER} (MC 1.21.1)..."
echo "Tip: create a Superflat Creative world and run: /function roundtrip:demo_arena"
./gradlew ":${LOADER}:runClient"
