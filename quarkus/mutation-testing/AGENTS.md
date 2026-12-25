# AGENTS.md: quarkus/mutation-testing

Instructions for coding agents working in this demo. The repository rules in `/AGENTS.md` also apply.

- The gaps are on purpose: `OrderResourceTest` must not test that other roles are rejected, and `TransferServiceTest` must
  not test a transfer that fails. The missing tests live in `scripts/missing-test-access.patch` and
  `scripts/missing-test-transaction.patch`.
- The code and the output are on the slides of the talk "Green Tests, Open Endpoint". When `OrderResource`,
  `TransferService`, their tests or a version change, the slides change too.
- `TransferService` takes the money out before it checks the target. That order is what the demo shows.
- Keep the extension in the `provided` scope: with `test`, dev mode does not load it.
- Do not set `rerunFailingTestsCount` in Surefire: with 0.1.1 a rerun resets the mutation report.
- Run `make story` before handing changes back. It checks the result of every act.
