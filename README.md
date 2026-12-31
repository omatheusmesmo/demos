# demos

Runnable demos that accompany the articles at [blog.omatheusmesmo.dev](https://blog.omatheusmesmo.dev). Each demo
backs the claims of its articles with tests you can run, so every behaviour described in a post can be checked
on your machine.

## Demos

| Area | Demo | What it shows | Articles |
|---|---|---|---|
| Quarkus | [`quarkus/reactive-core`](quarkus/reactive-core) | Who runs your code in Quarkus: event loop, worker and virtual threads across REST, REST Client, PostgreSQL, Kafka, Redis and the Scheduler, proven by tests that assert the thread | Inside the Quarkus reactive core (series) |
| Quarkus | [`quarkus/profiling-toolbox`](quarkus/profiling-toolbox) | One intentional CPU, allocation, lock, heap and pinning defect per Java profiling tool, with flamegraphs, JFR, heap dumps and MCP analysis | Java performance analysis tooling |
| Quarkus | [`quarkus/mutation-testing`](quarkus/mutation-testing) | Tests that stay green when `@RolesAllowed` or `@Transactional` is deleted, the mutation run that notices, and the tests that were missing | Talk: [Green Tests, Open Endpoint](https://talks.omatheusmesmo.dev/testes-verdes-endpoint-aberto/en.html) |
| Quarkus | [`quarkus/intro`](quarkus/intro) (submodule) | A first Quarkus application: CRUD API and presentation slides | |
| Quarkus | [`quarkus/cloud-native`](quarkus/cloud-native) (submodule) | Native executables on Knative: cold start, memory and a load benchmark | [Quarkus native on Knative](https://blog.omatheusmesmo.dev/en/posts/quarkus-native-knative-cold-start/) |
| Quarkus LangChain4j | [`quarkus-langchain4j/onthinking`](quarkus-langchain4j/onthinking) (submodule) | `@OnThinking` in a customer support bot | |
| Quarkus LangChain4j | [`quarkus-langchain4j/incident-response-sre`](quarkus-langchain4j/incident-response-sre) (submodule) | An SRE incident response agent: ChatModel, agentic and Quarkus Flow layers | |
| Cloud | [`cloud/floci-aws`](cloud/floci-aws) (submodule) | Local AWS for Quarkus through Floci and Dev Services | |
| Cloud | [`cloud/floci-oci`](cloud/floci-oci) | Oracle Cloud on localhost: an expense receipts pipeline on OCI PostgreSQL, Vault, pre-authenticated uploads, Queue with a dead-letter queue and KMS envelope encryption, all on floci-oci, provisioned by Terraform/OpenTofu | Oracle Cloud on localhost with floci-oci |
| Cloud | [`cloud/four-skies`](cloud/four-skies) | Hexagonal architecture on AWS, Azure, Google Cloud and Oracle Cloud at once: one domain in plain Java, one contract for storage and one for queues that every adapter runs, and the gaps it finds in the four Floci emulators | |
| Cloud | [`cloud/rainy-day`](cloud/rainy-day) | The days when the cloud fails, rehearsed on a laptop: repeated SQS deliveries, sales lost in DynamoDB, an expired Kinesis iterator and the errors that retries hide, with AWS FIS experiments on Floci | |
| Java | [`java/javaee-legacy-modernization`](java/javaee-legacy-modernization) | A Java EE 8 application on Java 8 and a roadmap of checked cards that migrates it to Java 25 and Jakarta EE 11 on Open Liberty, for a live IBM Bob demo | |
| Java | [`java/modern-desktop`](java/modern-desktop) | The same desktop application in Swing, JavaFX, SWT, GTK 4, Qt, Compose, Dear ImGui, SDL3 and an embedded browser, some also with Quarkus and Spring Boot, with a benchmark of start up, memory and lines of code | |

## Layout

```
demos/
├── tooling/        reusable scripts, independent of any demo (benchmarks, Quarkus upgrades)
├── quarkus/              Quarkus demos
├── quarkus-langchain4j/  Quarkus LangChain4j demos
├── cloud/                cloud provider demos
├── java/                 Java and Jakarta EE demos
└── .github/              one workflow per in-tree demo, built on reusable workflows
```

Demos are grouped by area, named after their domain. An area folder appears with its first demo. Each demo builds
and runs from its own folder and has its own README.

Some demos live in their own repository and appear here as git submodules. Clone everything with:

```shell
git clone --recurse-submodules https://github.com/omatheusmesmo/demos.git
```

or, in an existing clone, `git submodule update --init --recursive`.

To add a demo, read [CONTRIBUTING.md](CONTRIBUTING.md).
