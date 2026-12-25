# quarkus/mutation-testing

Do your tests notice when somebody deletes `@RolesAllowed`, or `@Transactional`? In these two applications they do not,
and [Quarkus Mutation Testing](https://github.com/quarkiverse/quarkus-mutation-testing) says so. It is the demo of the
talk "Green Tests, Open Endpoint", and its code is the code of the slides.

| Lab | The rule | What its test checks | What it does not check |
|---|---|---|---|
| [`labs/access`](labs/access) | `GET /orders` is `@RolesAllowed("admin")` | An administrator gets a `200` | Another role gets a `403` |
| [`labs/transaction`](labs/transaction) | A transfer is `@Transactional` | The money arrives | Nothing moves when the transfer fails halfway |

Built on Quarkus 4.0.2.1, Quarkus Mutation Testing 0.1.1 and Java 25.

## Prerequisites

- Java 25. With SDKMAN, `sdk env` picks it from `.sdkmanrc`.

No Docker: the database of `labs/transaction` is H2, in memory. The tests use a free port, so nothing has to be stopped
first.

## The story

The commands run `labs/access`. Add `LAB=transaction` for the other one.

| Act | Command | `access` | `transaction` |
|---|---|---|---|
| The tests are green | `make test` | 2 tests pass | 1 test passes |
| Delete the rule, and they still are | `make delete-rule test` | 2 tests pass | 1 test passes |
| Put it back, and run the mutants | `make reset mutants` | 1 killed, 1 survived | 1 survived |
| Add the missing test | `make missing-test mutants` | 2 killed | 1 killed |
| Start again | `make reset` | | |

The survivors are reported by name:

```
No test notices when OrderResource#orders is no longer @RolesAllowed. Reached by: OrderResourceTest
No test notices when TransferService#transfer is no longer @Transactional. Reached by: TransferServiceTest
```

The missing tests are in [`scripts/`](scripts), as patches, for whoever does not want to type them on stage.

`make reset` is `git checkout -- labs`: it discards every change under `labs/` that is not committed or staged.

## In dev mode

`make dev` starts `labs/access` in dev mode. Press `m` to run the mutants, and `d` to open the Dev UI, which lists them: the
terminal does not print the survivors. `labs/transaction` has no HTTP server, so it has no Dev UI.

The extension has the `provided` scope here. With `test`, which is enough for `mvn test`, dev mode does not load it. With
`provided` it does, and the extension still stays out of the packaged application.

## Rehearsing

```shell
make story
```

runs the three acts of both labs on copies under `target/story` and fails when one of them does not end as the table
says. The sources stay as they are. Run it once before a talk: it also fills the local Maven repository, so the live run
does not need the network.

## What the tests prove

- `OrderResourceTest.adminSeesTheOrders`: an administrator gets a `200`. It does not prove that anybody else is kept out,
  which is the point of the demo.
- `OrderResourceTest.blankItemIsRejected`: a blank item gets a `400`. This one kills the mutant that removes `@NotBlank`.
- `TransferServiceTest.moneyArrives`: 30 leave one account and reach the other. It does not prove that a failed transfer
  is undone: without the transaction, the 30 are gone.
