# Quarkus Profiling Toolbox

A checkout and billing Quarkus microservice with one reproducible bottleneck per performance analysis tool, plus production observability endpoints (`/q/health/ready` and `/q/metrics`). It exists to make claims about Java performance tooling checkable: every tool produces one artifact you can open, and every artifact comes from a realistic service path you can trigger with a `curl` call.

This demo is the lightweight companion of [`quarkus/reactive-core`](../reactive-core). That demo has the rigorous Hyperfoil benchmark and the published numbers; this one has the profiling layer and a local mode that runs without Docker.

The project skeleton was generated with `quarkus create app` on the `4.0.1` platform BOM, with the `rest-jackson`, `jfr`, `smallrye-health` and `micrometer-registry-prometheus` extensions.

## Endpoints

| Endpoint | Bottleneck / Role | What the tool should show |
|---|---|---|
| `GET /api/v1/payments/verify-signature?payload=order-1001&rounds=40000` | uncached iterative SHA-256 verification | one wide plateau in a CPU flamegraph |
| `GET /api/v1/reports/statement?accountId=acct-42&lines=4000` | per-line `byte[]` and `String` churn | allocation flamegraph and `profiling.toolbox.AllocationBurst` events |
| `GET /api/v1/inventory/reserve?sku=SKU-100&quantity=1&holdMillis=5` | global monitor held across all SKUs | contended monitor time in a lock flamegraph and `profiling.toolbox.LockContention` |
| `POST /api/v1/audit/snapshots?megabytes=1&source=checkout` | unbounded static cache without eviction | dominator chain to `AuditCacheService.SNAPSHOT_CACHE` in a heap dump |
| `GET /api/v1/audit/snapshots` | read-only cache footprint | current entries and retained bytes |
| `DELETE /api/v1/audit/snapshots` | clears the audit cache | retained bytes back to zero |
| `GET /api/v1/tax/calculate?region=BR&amountCents=10000` | blocking class initializer on a virtual thread | `jdk.VirtualThreadPinned` in JFR on Java 25 |
| `GET /q/health/ready` | readiness probe | `UP` status plus audit cache entries and retained bytes |
| `GET /q/metrics` | Prometheus metrics | JVM memory, GC, HTTP and thread metrics |

The application also emits `profiling.toolbox.AllocationBurst`, `profiling.toolbox.LockContention` and `profiling.toolbox.RetainedMemory` custom JFR events. Adding `quarkus-jfr` gives you the Quarkus REST and runtime events too.

## Prerequisites

- Java 25 (`sdk env` picks it from `.sdkmanrc`)
- JBang, for the load generator and the Jafar MCP server
- Node.js, for the heap dump MCP server
- Docker, only for `make bench` and container runs
- JDK Mission Control, optional, to open `.jfr` files with a GUI
- Eclipse MAT, optional, for the batch leak report

`make setup` downloads async-profiler 4.6 into `.tools/` if `asprof` is not already on `PATH`.

## Quick start

```shell
make test
make setup
make run
make profile TOOL=all
make stop
```

Artifacts land in `artifacts/`:

```
artifacts/
├── startup.html          wall-clock startup flamegraph (make measure TOOL=startup)
├── cpu.html              CPU flamegraph
├── alloc.html            allocation flamegraph
├── lock.html             lock flamegraph
├── toolbox.jfr           JFR recording
├── jfr-summary.txt       jfr summary output
├── jfr-quarkus.txt       Quarkus JFR events
├── jfr-custom.txt        custom profiling.toolbox events
├── leak.hprof            heap dump
└── mat-report/           MAT Leak Suspects report, when MAT_HOME is set
```

## One tool at a time

```shell
make profile TOOL=cpu
make profile TOOL=alloc
make profile TOOL=lock
make profile TOOL=jfr
make profile TOOL=heap
```

`DURATION` (seconds, default 30) and the per-mode rates `RATE_CPU`, `RATE_ALLOC` and `RATE_LOCK` can be overridden:

```shell
DURATION=10 RATE_CPU=300 make profile TOOL=cpu
MAT_HOME=/opt/mat make profile TOOL=heap
```

`CPU_EVENT` defaults to `itimer`, which works inside containers. On bare metal with `perf_events` access, `CPU_EVENT=cpu` gives the same samples with lower overhead. Keep `DURATION` at 10 or above: the JBang load generator takes a few seconds to start, and a shorter window can finish before traffic begins. The JFR summary and the custom events are written as text so an agent can read them without opening the binary recording.

The load generator is `jbang wrk2@hyperfoil`, the same one-line recipe the Quarkus team uses for quick tests. It runs an open model with a constant arrival rate, so a slow server shows up as latency and unsent requests instead of quietly lowering the load. See [coordinated omission](https://quarkus.io/guides/performance-measure).

## Using the MCP servers

`.mcp.json` registers two servers, so an agent can read the artifacts instead of guessing from code:

```json
{
  "mcpServers": {
    "jafar": { "command": "jbang", "args": ["jafar-mcp@btraceio", "--stdio"] },
    "memory-analyzer": { "command": "npx", "args": ["-y", "jvm-heap-dump-mcp"] }
  }
}
```

Questions that work after `make profile TOOL=all`:

- Open `artifacts/toolbox.jfr`, run `jfr_diagnose`, and tell me which thread state dominates.
- Compare `artifacts/toolbox.jfr` with a baseline recording and report only significant regressions.
- Open `artifacts/leak.hprof`, find the Leak Suspects, and give me the path to GC roots of the biggest retainer.
- Show the allocation flamegraph and name the method that allocates the most.

Jafar also offers `jfr_compare`, `profile_compare`, `jfr_use` and `jfr_tsa`, which keep the answer small enough for a model context. The heap MCP wraps Eclipse MAT and exposes `get_leak_suspects`, `get_dominator_tree` and `get_path_to_gc_roots`.

## Rigorous load with the shared tooling

`make bench` builds the JVM container image, then calls `../../tooling/bench/run.sh`. That script follows the [Quarkus performance guide](https://quarkus.io/guides/performance-measure) and the [reference lab](https://github.com/quarkusio/spring-quarkus-perf-comparison): a fresh JVM per iteration, two minutes of warmup, a 30 second cooldown, `-Xms` equal to `-Xmx`, `-XX:ActiveProcessorCount` matching the CPU set, separate CPUs for the application, the load generator and the dependencies, and RSS from `docker top` rather than `docker stats`.

```shell
TARGET_PATH=/api/v1/payments/verify-signature RATES="100 200 300 400" make bench
```

The summary goes to `benchmark/results/<date>.md` and the structured metrics JSON to `benchmark/results/<date>.json`. Raw Hyperfoil output stays under `benchmark/results/raw/`, which the repository ignores.

## Full Quarkus performance toolchain

The demo is ready for every tool the Quarkus performance team uses. Local tools have a command below. Lab tools have configuration and links, and need external infrastructure.

| Area | Command or file |
|---|---|
| Time to first request | `make measure TOOL=ttfr` |
| Startup wall-clock flamegraph | `make measure TOOL=startup` |
| Native Memory Tracking | `make measure TOOL=memory` |
| Per thread CPU and context switches | `make measure TOOL=pidstat` |
| RSS the way cgroups count it | `make measure TOOL=rss` |
| JMH microbenchmark | `make jmh` or `make jmh PROFILE=jfr` |
| Horreum result upload | `make horreum FILE=benchmark/results/<date>.json` |
| qDup lab orchestration | `lab/qdup.yaml` |
| Cryostat in Kubernetes | `docs/cryostat.md` |

The complete mapping, with a source link for each tool, is in [`docs/quarkus-tooling.md`](docs/quarkus-tooling.md). The Quarkus team's own choices are visible in its [performance guide](https://quarkus.io/guides/performance-measure), [reference lab](https://github.com/quarkusio/spring-quarkus-perf-comparison) and [Zulip discussions](https://quarkusio.zulipchat.com).

## Why these bottlenecks

The Quarkus performance team makes the same choices in its own benchmark: an open load model, CPU isolation, RSS instead of heap, and numbers you can reproduce. Once the number is trustworthy, the next question is what the JVM was doing. This demo keeps that second step small enough to run on a laptop.

Related material:

- [Quarkus performance guide](https://quarkus.io/guides/performance-measure)
- [Quarkus JFR guide](https://quarkus.io/guides/jfr)
- [async-profiler](https://github.com/async-profiler/async-profiler)
- [Eclipse MAT batch mode](https://help.eclipse.org/latest/topic/org.eclipse.mat.ui.help/tasks/batch.html)
- [Jafar MCP](https://github.com/btraceio/jafar)
- [`quarkus/reactive-core` benchmark results](../reactive-core/benchmark/results)
