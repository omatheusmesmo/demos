# AGENTS.md: quarkus/profiling-toolbox

Instructions for coding agents working in this demo. The repository rules in `/AGENTS.md` also apply.

## What this demo is

A checkout and billing Quarkus microservice with one reproducible performance hot spot per analysis tool, plus health (`/q/health/ready`) and Prometheus metrics (`/q/metrics`). Each endpoint exists so a CLI, flamegraph viewer, JFR or heap dump has something unambiguous to show. Keep each defect isolated in its own domain package and keep the response small.

| Package | Endpoint | Defect | Tool that exposes it |
|---|---|---|---|
| `payments` | `GET /api/v1/payments/verify-signature` | uncached iterative SHA-256 verification | `asprof -e cpu`, JFR `ExecutionSample` |
| `reports` | `GET /api/v1/reports/statement` | short lived byte arrays and strings per line | `asprof -e alloc`, JFR custom event |
| `inventory` | `GET /api/v1/inventory/reserve` | coarse-grained monitor held across all SKUs | `asprof -e lock`, JFR custom event |
| `audit` | `POST/GET/DELETE /api/v1/audit/snapshots` | unbounded in-memory cache retained from static field | heap dump, Eclipse MAT, JFR custom event |
| `tax` | `GET /api/v1/tax/calculate` | blocking class initializer on a virtual thread | JFR `VirtualThreadPinned` |
| `health` | `GET /q/health/ready` | readiness probe with audit cache footprint | readiness polling (`wait_for_app`, `ttfr`) |
| `events` | — | custom JFR events | `jfr print --events profiling.toolbox.*` |

## Rules

- Keep the JFR event names stable: `profiling.toolbox.*`. The MCP tools and the scripts query them by name.
- Consume allocated objects through the volatile sink in `StatementExportService`. Removing it lets the JIT eliminate
  the allocation and makes the alloc flamegraph empty.
- Do not commit anything under `artifacts/`, `.tools/` or `benchmark/results/raw/`.
- Scripts in `scripts/` may name these endpoints. Generic load logic belongs in `/tooling/bench`, which this
  demo calls from `scripts/bench.sh`.
- Every behaviour has a test under `src/test/java`. Run `make test` before handing changes back.
- Update `README.md` when an endpoint, artifact or tool changes. (`make measure TOOL=startup` generates `artifacts/startup.html` via `-agentpath`.)
- Code, scripts, documentation and commits are in English. Conventional Commits with scope
  `quarkus/profiling-toolbox`. Never push.
