# Cryostat for containerized JVMs

Cryostat is what the Quarkus team recommends when the application runs in pods instead of on bare metal. Francesco
Nigro's summary in the Quarkus Zulip was that bare metal can just use async-profiler, while pods should use
Cryostat because it creates a sidecar that collects and reports JFR data without custom scripts.

This demo does not start a cluster. It is ready for one:

- The application already depends on `quarkus-jfr`, so Cryostat's `Quarkus` recording template is available.
- Install Cryostat with the Operator or the Helm chart: https://cryostat.io/get-started
- Discover the target either with the Cryostat Java agent or with a Service port named `jfr-jmx` (9091).
- Create a recording with the `Quarkus` template, then download the `.jfr` and analyze it with the same commands
  as `make profile TOOL=jfr`, or with the `jafar` MCP.

The agent configuration is documented at https://cryostat.io/docs. The relevant write switch is
`cryostat.agent.api.writes-enabled`, which can be set through `CRYOSTAT_AGENT_API_WRITES_ENABLED`.

Once a recording has been downloaded into `artifacts/`, the agent workflow is unchanged: ask an agent to open
the file with Jafar, run `jfr_diagnose`, and compare it against a baseline with `jfr_compare`.
