#!/usr/bin/env bash
# Runs the JMH microbenchmark of the CPU hot spot. Supports jfr and async-profiler profiles.
# Usage: jmh.sh [jfr|async|none]
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
source "$ROOT/scripts/common.sh"

PROFILE=${1:-${JMH_PROF:-none}}
PROF_ARGS=()

case "$PROFILE" in
    jfr) PROF_ARGS+=("-prof" "jfr") ;;
    async)
        [ -n "${ASPROF_LIB:-}" ] || { echo "ASPROF_LIB must point to libasyncProfiler.so" >&2; exit 1; }
        PROF_ARGS+=("-prof" "async:libPath=$ASPROF_LIB;output=flamegraph;dir=$ARTIFACTS")
        ;;
    none) ;;
    *) echo "unknown JMH profile: $PROFILE" >&2; exit 1 ;;
esac

POM="$ROOT/benchmark/jmh/pom.xml"
cd "$ROOT"
./mvnw -B -q -f "$POM" package

cd "$ARTIFACTS"
java -jar "$ROOT/benchmark/jmh/target/benchmarks.jar" \
    -f 1 -wi 2 -i 3 -w 1s -r 1s \
    "${PROF_ARGS[@]}"
