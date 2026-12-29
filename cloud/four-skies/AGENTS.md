# AGENTS.md: cloud/four-skies

Instructions for coding agents working on this demo. The repository rules in `/AGENTS.md` also apply.

## Rules

- `core` has no compile dependency. An annotation of a framework there is a design error, not a convenience.
- A new behaviour of a port starts as a test in `contract`, and every adapter has to pass it. An adapter has no
  behaviour test of its own.
- An SDK type never leaves its adapter module.
- The applications do not use Dev Services. `Provisioner` creates the buckets and queues, for emulators only.
- Keep the image versions equal in `compose.yaml`, the `Floci*` test classes and the README.
- A difference between clouds is not a gap of an emulator. Before you add a `@KnownGap`, check the documentation of the
  cloud, the documentation of the emulator (some checks are opt-in) and its open issues.
- `@KnownGap(intermittent = true)` is for races only, because it skips the test on the pinned image.

## Build and test

`make test` needs Docker and nothing else. Each cloud can run alone: `make test-oci`.
