#!/usr/bin/env bash
# Produces one analysis artifact per tool. The application must already be running (except for startup).
# Usage: profile.sh cpu|alloc|lock|jfr|heap|startup|all
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
source "$ROOT/scripts/common.sh"

MODE=${1:?usage: profile.sh cpu|alloc|lock|jfr|heap|startup|all}
DURATION=${DURATION:-30}
LOAD_DURATION="${DURATION}s"
RATE_CPU=${RATE_CPU:-200}
RATE_ALLOC=${RATE_ALLOC:-100}
RATE_LOCK=${RATE_LOCK:-100}
CPU_EVENT=${CPU_EVENT:-itimer}
MAT_HOME=${MAT_HOME:-}

run_load() {
    local path=$1 rate=$2 log=$3
    bash "$ROOT/scripts/load.sh" "$path" "$rate" "$LOAD_DURATION" > "$ARTIFACTS/$log" 2>&1 &
    LOAD_PID=$!
}

stop_load() {
    [ -n "${LOAD_PID:-}" ] && wait "$LOAD_PID" || true
    LOAD_PID=
}

profile_cpu() {
    local pid
    pid=$(require_pid)
    echo "CPU flamegraph for PID $pid"
    run_load "/api/v1/payments/verify-signature" "$RATE_CPU" "cpu-load.log"
    "$(asprof_command)" -d "$DURATION" -e "$CPU_EVENT" -f "$ARTIFACTS/cpu.html" "$pid"
    stop_load
}

profile_alloc() {
    local pid
    pid=$(require_pid)
    echo "Allocation flamegraph for PID $pid"
    run_load "/api/v1/reports/statement" "$RATE_ALLOC" "alloc-load.log"
    "$(asprof_command)" -d "$DURATION" -e alloc -f "$ARTIFACTS/alloc.html" "$pid"
    stop_load
}

profile_lock() {
    local pid
    pid=$(require_pid)
    echo "Lock flamegraph for PID $pid"
    run_load "/api/v1/inventory/reserve" "$RATE_LOCK" "lock-load.log"
    "$(asprof_command)" -d "$DURATION" -e lock -f "$ARTIFACTS/lock.html" "$pid"
    stop_load
}

profile_jfr() {
    local pid jfr
    pid=$(require_pid)
    jfr=$(command -v jfr || echo "${JAVA_HOME:-}/bin/jfr")
    echo "JFR recording for PID $pid"
    jcmd "$pid" JFR.start name=toolbox settings=profile filename="$ARTIFACTS/toolbox.jfr"
    run_load "/api/v1/payments/verify-signature" "$RATE_CPU" "jfr-load-cpu.log"
    stop_load
    run_load "/api/v1/reports/statement" "$RATE_ALLOC" "jfr-load-alloc.log"
    stop_load
    run_load "/api/v1/inventory/reserve" "$RATE_LOCK" "jfr-load-lock.log"
    stop_load
    run_load "/api/v1/tax/calculate" 20 "jfr-load-pinning.log"
    stop_load
    jcmd "$pid" JFR.dump name=toolbox filename="$ARTIFACTS/toolbox.jfr"
    jcmd "$pid" JFR.stop name=toolbox
    "$jfr" summary "$ARTIFACTS/toolbox.jfr" > "$ARTIFACTS/jfr-summary.txt"
    "$jfr" print --categories Quarkus "$ARTIFACTS/toolbox.jfr" > "$ARTIFACTS/jfr-quarkus.txt"
    "$jfr" print --events profiling.toolbox.AllocationBurst,profiling.toolbox.LockContention,profiling.toolbox.RetainedMemory \
        "$ARTIFACTS/toolbox.jfr" > "$ARTIFACTS/jfr-custom.txt"
}

profile_heap() {
    local pid
    pid=$(require_pid)
    echo "Resetting and retaining eight megabytes of audit snapshots before heap dump"
    curl -sf -X DELETE "$BASE_URL/api/v1/audit/snapshots" >/dev/null
    for _ in $(seq 1 8); do
        curl -sf -X POST "$BASE_URL/api/v1/audit/snapshots?megabytes=1&source=checkout" >/dev/null
    done
    rm -f "$ARTIFACTS/leak.hprof"
    jcmd "$pid" GC.heap_dump "$ARTIFACTS/leak.hprof"
    if [ -n "$MAT_HOME" ]; then
        "$MAT_HOME/ParseHeapDump.sh" "$ARTIFACTS/leak.hprof" org.eclipse.mat.api:suspects
        unzip -oq "$ARTIFACTS/leak_Leak_Suspects.zip" -d "$ARTIFACTS/mat-report"
        echo "MAT report at $ARTIFACTS/mat-report/index.html"
    fi
}

case "$MODE" in
    cpu) profile_cpu ;;
    alloc) profile_alloc ;;
    lock) profile_lock ;;
    jfr) profile_jfr ;;
    heap) profile_heap ;;
    startup) bash "$ROOT/scripts/measure.sh" startup ;;
    all)
        for step in cpu alloc lock jfr heap; do
            bash "$0" "$step"
        done
        ;;
    *) echo "unknown mode: $MODE" >&2; exit 1 ;;
esac

echo "Artifacts in $ARTIFACTS"
