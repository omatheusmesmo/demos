#!/usr/bin/env bash
# Shared helpers for the profiling scripts. Sourced, never executed directly.
set -euo pipefail

ROOT=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
ARTIFACTS=${ARTIFACTS:-"$ROOT/artifacts"}
PID_FILE="$ARTIFACTS/app.pid"
BASE_URL=${BASE_URL:-http://localhost:8080}

mkdir -p "$ARTIFACTS"

asprof_command() {
    if [ -n "${ASPROF:-}" ]; then
        echo "$ASPROF"
    elif [ -x "$ROOT/.tools/asprof" ]; then
        echo "$ROOT/.tools/asprof"
    else
        echo "asprof"
    fi
}

asprof_lib() {
    if [ -n "${ASPROF_LIB:-}" ]; then
        echo "$ASPROF_LIB"
        return
    fi
    local found=""
    if [ -d "$ROOT/.tools" ]; then
        found=$(find "$ROOT/.tools" -type f \( -name 'libasyncProfiler.so' -o -name 'libasyncProfiler.dylib' \) | head -1)
    fi
    if [ -n "$found" ]; then
        echo "$found"
        return
    fi
    local cmd dir
    cmd=$(command -v "$(asprof_command)" || true)
    if [ -n "$cmd" ]; then
        dir=$(cd "$(dirname "$(readlink -f "$cmd")")/.." && pwd)
        found=$(find "$dir" -type f \( -name 'libasyncProfiler.so' -o -name 'libasyncProfiler.dylib' \) | head -1)
    fi
    [ -n "$found" ] || { echo "libasyncProfiler not found. Run 'make setup' first." >&2; exit 1; }
    echo "$found"
}

app_pid() {
    if [ -f "$PID_FILE" ]; then
        cat "$PID_FILE"
    else
        jps -l | awk '/quarkus-run\.jar/ {print $1; exit}'
    fi
}

require_pid() {
    local pid
    pid=$(app_pid)
    [ -n "$pid" ] || { echo "No running application. Run 'make run' first." >&2; exit 1; }
    echo "$pid"
}

wait_for_app() {
    local url="$BASE_URL/q/health/ready"
    for _ in $(seq 1 120); do
        curl -sf "$url" >/dev/null && return
        sleep 0.25
    done
    echo "Application did not answer at $BASE_URL" >&2
    exit 1
}
