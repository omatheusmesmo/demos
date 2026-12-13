#!/usr/bin/env bash
# Measures one endpoint with the shared Hyperfoil tooling of this repository.
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
TOOLING=$(cd "$ROOT/../../tooling/bench" && pwd)
IMAGE=${IMAGE:-profiling-toolbox:jvm}
TARGET_PATH=${TARGET_PATH:-/api/v1/payments/verify-signature}
RATES=${RATES:-"100 200 300 400"}
STAMP=${STAMP:-$(date +%Y-%m-%d)}
OUT="$ROOT/benchmark/results/raw/$STAMP/toolbox"
SUMMARY="$ROOT/benchmark/results/$STAMP.md"

(cd "$ROOT" && ./mvnw -B -q package -DskipTests)
docker build -q -f "$ROOT/src/main/docker/Dockerfile.jvm" -t "$IMAGE" "$ROOT"

IMAGE="$IMAGE" TARGET_PATH="$TARGET_PATH" RATES="$RATES" OUT_DIR="$OUT" \
    NETWORK= "$TOOLING/run.sh"

{
    echo "# Benchmark $STAMP, profiling toolbox"
    echo
    echo "Endpoint: $TARGET_PATH. Machine: $(lscpu | sed -n 's/^Model name: *//p'), $(nproc) logical CPUs."
    echo "Load: Hyperfoil open model, one fresh JVM per iteration, 2m warmup and 30s cooldown."
    echo
    echo "| Variant | Target/s | Achieved/s | p50 ms | p99 ms | Errors % | Unsent | CPU % | RSS MiB | GC ms | Other CPU % |"
    echo "|---|---|---|---|---|---|---|---|---|---|---|"
    python3 -I "$TOOLING/summarize.py" rows toolbox "$OUT"
} > "$SUMMARY"

python3 - "$STAMP" "$TARGET_PATH" "$RATES" "$OUT" "$TOOLING" > "$ROOT/benchmark/results/$STAMP.json" <<'PY'
import datetime, json, pathlib, platform, statistics, sys

stamp, target, rates_raw, out_dir, tooling_dir = sys.argv[1:6]
sys.path.insert(0, tooling_dir)
import summarize

variant_dir = pathlib.Path(out_dir)
iterations = sorted(d for d in variant_dir.glob("iteration-*") if (d / "done").exists())
rates = sorted({int(d.name.split("-")[1]) for i in iterations for d in i.glob("rate-*")})

results = []
for rate in rates:
    loads, usage, pauses = [], [], []
    for iteration in iterations:
        rate_dir = iteration / f"rate-{rate}"
        metrics = summarize.load_metrics(rate_dir / "all.json")
        loads.append(metrics)
        usage.append(summarize.resources(rate_dir / "samples.txt", metrics["window"]))
        pauses.append(summarize.gc_pause_ms(iteration / "gc.log", metrics["window"]))
    results.append({
        "rate": rate,
        "achieved_rps": round(statistics.median([m["achieved"] for m in loads]), 2),
        "p50_ms": round(statistics.median([m["p50"] for m in loads]), 2),
        "p99_ms": round(statistics.median([m["p99"] for m in loads]), 2),
        "errors_pct": round(statistics.median([m["errors"] for m in loads]), 2),
        "unsent": round(statistics.median([m["unsent"] for m in loads]), 2),
        "cpu_pct": round(statistics.median([u["cpu"] for u in usage]), 2),
        "rss_mib": round(statistics.median([u["rss"] for u in usage]), 2),
        "gc_ms": round(statistics.median(pauses), 2),
        "other_cpu_pct": round(statistics.median([u["other"] for u in usage]), 2),
    })

print(json.dumps({
    "$schema": "urn:profiling-toolbox:benchmark:1.0",
    "timestamp": datetime.datetime.now(datetime.timezone.utc).isoformat(),
    "endpoint": target,
    "rates": rates_raw.split(),
    "machine": platform.processor() or platform.machine(),
    "results": results,
}, indent=2))
PY

echo "Summary written to $SUMMARY"
