# Tooling used by the Quarkus performance team

This file maps every tool the Quarkus team uses to evaluate an application to a command in this demo. Local means
you can run it here. Lab means it needs external infrastructure, but the configuration is ready.

| Tool | Used by Quarkus for | In this demo | Source |
|---|---|---|---|
| Hyperfoil | throughput and latency without coordinated omission | `make bench` and every `make profile` load | https://quarkus.io/guides/performance-measure |
| qDup | orchestrating commands across lab machines | `lab/qdup.yaml` example, needs sshd | https://github.com/Hyperfoil/qDup |
| Horreum | storing results and detecting regressions | `scripts/horreum.sh`, needs an instance and API key | https://github.com/Hyperfoil/Horreum |
| JFR | JVM events, Quarkus REST and runtime events | `make profile TOOL=jfr` with `quarkus-jfr` | https://quarkus.io/guides/jfr |
| JFR CLI | reading a recording without a GUI | `artifacts/jfr-summary.txt` and `jfr-quarkus.txt` | https://openjdk.org/jeps/328 |
| `async-profiler` | CPU, allocation, lock and startup wall-clock flamegraphs | `make profile TOOL=cpu\|alloc\|lock` and `make measure TOOL=startup` | https://github.com/async-profiler/async-profiler |
| Eclipse MAT | heap dumps, dominator tree, leak suspects | heap dump plus `memory-analyzer` MCP; batch via `MAT_HOME` | https://eclipse.dev/mat |
| JMH | microbenchmarks of hot code (`SignatureVerifierBenchmark`) | `make jmh` and `make jmh PROFILE=jfr` | https://github.com/openjdk/jmh |
| Native Memory Tracking | native memory by area | `make measure TOOL=memory` | https://quarkus.io/guides/performance-measure |
| TTFR polling | time to first request via `/q/health/ready`, not framework reported startup | `make measure TOOL=ttfr` | https://quarkus.io/guides/performance-measure |
| `pidstat` | per thread CPU, voluntary and involuntary context switches | `make measure TOOL=pidstat`, needs sysstat | https://quarkus.io/blog/when-the-jit-cant-keep-up |
| RSS with `ps` / `docker top` | real resident memory, never `docker stats` | `make measure TOOL=rss` and `tooling/bench/run.sh` | https://quarkus.io/guides/performance-measure |
| `taskset` and cgroups | CPU isolation between app, load generator and database | `tooling/bench/run.sh` | https://github.com/quarkusio/spring-quarkus-perf-comparison |
| GC logs | pause times inside the measured window | `tooling/bench/run.sh` and `summarize.py` | https://github.com/quarkusio/spring-quarkus-perf-comparison |
| JBang | running Hyperfoil, JMH and MCP servers without installs | used throughout | https://jbang.dev |
| Cryostat | JFR and profiling for containerized JVMs | documented in `docs/cryostat.md`, needs a cluster | https://cryostat.io |
| Quarkus Agent MCP | documentation and dev tools for coding agents | installed globally, not needed for measurement | https://quarkus.io/guides/agent-mcp |

## Agent-facing analysis

The `.mcp.json` of this demo registers `jafar` and `memory-analyzer`. Jafar reads JFR, HPROF, pprof and OTLP
profiles and exposes `jfr_diagnose`, `jfr_compare`, `jfr_use` and `jfr_tsa`, which keep the answer short enough for
a model context. The heap MCP wraps Eclipse MAT. Both are also installed globally for all local agents.

Related Quarkus discussions:

- async-profiler and JFR choice by environment: https://quarkusio.zulipchat.com/#narrow/channel/187038-dev/topic/Vert.2Ex.20ThreadPools.20and.20Quarkus.20configuration.20best.20practice
- Jafar recommended by Francesco Nigro: https://quarkusio.zulipchat.com/#narrow/channel/187038-dev/topic/JBoss.20Logging.20and.20copy.20on.20write.20map/near/637202771
- wish for an Eclipse MAT MCP server: https://quarkusio.zulipchat.com/#narrow/channel/187038-dev/topic/Service.20start.2Fstop/near/612163968
- Hyperfoil reporting and coordinated omission: https://quarkusio.zulipchat.com/#narrow/channel/187038-dev/topic/hyperfoil.20wrk.20made.20easy
