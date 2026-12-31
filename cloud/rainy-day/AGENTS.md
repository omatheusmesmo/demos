# AGENTS.md: cloud/rainy-day

Instructions for coding agents working on this demo. The repository rules in `/AGENTS.md` also apply.

## Rules

- Each package is one chapter: the version that breaks, the version that holds, and a test that proves both. Do not fix
  the version that breaks.
- Only use a fault that AWS FIS has, with the same action, target and parameters. An option that exists only in the
  emulator does not belong here.
- A test asserts a behaviour that the AWS documentation describes. If only the emulator behaves that way, leave it out.
- Never assert a time in milliseconds or an exact number of lost sales: they change with the machine.
- Keep the Floci version equal in `application.properties` and the README.

## Build and test

`make test` needs Docker and nothing else. Dev Services start Floci. Each chapter runs alone: `make test-stock`.
