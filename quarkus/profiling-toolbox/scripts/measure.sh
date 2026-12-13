#!/usr/bin/env bash
# Measurements from the Quarkus performance guide: TTFR, startup flamegraph, native memory, CPU and RSS.
# Usage: measure.sh ttfr|startup|memory|pidstat|rss
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
source "$ROOT/scripts/common.sh"

MODE=${1:?usage: measure.sh ttfr|startup|memory|pidstat|rss}
PORT=${PORT:-8082}
JAR="$ROOT/target/quarkus-app/quarkus-run.jar"
PRIVATE_PID=

cleanup() {
    if [ -n "${PRIVATE_PID:-}" ]; then
        kill "$PRIVATE_PID" 2>/dev/null || true
    fi
}
trap cleanup EXIT

start_private_app() {
    local extra=$1
    local poll_interval=${2:-0.2}
    local max_attempts=${3:-150}
    [ -f "$JAR" ] || { echo "Run 'make package' first" >&2; exit 1; }
    java $extra -Dquarkus.http.port="$PORT" -jar "$JAR" > "$ARTIFACTS/measure-$PORT.log" 2>&1 &
    PRIVATE_PID=$!
    for _ in $(seq 1 "$max_attempts"); do
        curl -sf "http://localhost:$PORT/q/health/ready" >/dev/null && return
        sleep "$poll_interval"
    done
    echo "Private application did not start" >&2
    exit 1
}

stop_private_app() {
    if [ -n "${PRIVATE_PID:-}" ]; then
        kill "$PRIVATE_PID" 2>/dev/null || true
        wait "$PRIVATE_PID" 2>/dev/null || true
        PRIVATE_PID=
    fi
}

measure_ttfr() {
    local started stopped
    started=$(date +%s%N)
    start_private_app "" 0.05 600
    stopped=$(date +%s%N)
    echo "TTFR: $(( (stopped - started) / 1000000 )) ms"
    echo "The timestamp includes JVM bootstrap and library loading, not just Quarkus init."
    stop_private_app
}

measure_startup() {
    local lib started stopped
    lib=$(asprof_lib)
    rm -f "$ARTIFACTS/startup.html"
    started=$(date +%s%N)
    start_private_app "-agentpath:${lib}=start,event=wall,file=$ARTIFACTS/startup.html" 0.05 600
    stopped=$(date +%s%N)
    echo "Startup TTFR (with profiler agent): $(( (stopped - started) / 1000000 )) ms"
    stop_private_app
    [ -s "$ARTIFACTS/startup.html" ] || { echo "Startup flamegraph was not generated" >&2; exit 1; }
    echo "Startup flamegraph: $ARTIFACTS/startup.html"
}

measure_memory() {
    start_private_app "-XX:NativeMemoryTracking=detail" 0.2 150
    jcmd "$PRIVATE_PID" VM.native_memory baseline >/dev/null
    BASE_URL="http://localhost:$PORT" bash "$ROOT/scripts/load.sh" /api/v1/payments/verify-signature 100 10s > "$ARTIFACTS/memory-load.log" 2>&1 || true
    {
        echo "Native Memory Tracking adds 5 to 10 percent overhead."
        jcmd "$PRIVATE_PID" VM.native_memory summary.diff scale=MB
        jcmd "$PRIVATE_PID" VM.native_memory detail.diff scale=MB
    } > "$ARTIFACTS/nmt.txt"
    echo "Native memory report: $ARTIFACTS/nmt.txt"
    stop_private_app
}

measure_pidstat() {
    local pid
    pid=$(require_pid)
    if ! command -v pidstat >/dev/null 2>&1; then
        echo "pidstat is missing. Install sysstat, for example 'sudo dnf install sysstat'." >&2
        exit 1
    fi
    DURATION=${DURATION:-30}
    bash "$ROOT/scripts/load.sh" /api/v1/payments/verify-signature 100 "${DURATION}s" > "$ARTIFACTS/pidstat-load.log" 2>&1 &
    LOADER=$!
    pidstat -t -u -w -p "$pid" 1 "$DURATION" > "$ARTIFACTS/pidstat.txt"
    wait "$LOADER" || true
    echo "pidstat report: $ARTIFACTS/pidstat.txt"
}

measure_rss() {
    local pid rss
    pid=$(require_pid)
    rss=$(ps -o rss= -p "$pid" | tr -d ' ')
    echo "RSS: $(( rss / 1024 )) MiB from ps -o rss"
    echo "In a container use: docker top <CONTAINER> -o pid,rss,args"
    echo "Never use docker stats: it undercounts resident pages that cgroups do count."
}

case "$MODE" in
    ttfr) measure_ttfr ;;
    startup) measure_startup ;;
    memory) measure_memory ;;
    pidstat) measure_pidstat ;;
    rss) measure_rss ;;
    *) echo "unknown mode: $MODE" >&2; exit 1 ;;
esac
