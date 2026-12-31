# cloud/rainy-day

Most tests only know the days when the cloud works. This demo rehearses the other days on a laptop: a queue that delivers
an order again, sales that vanish, a stream that refuses calls and an iterator that expires.

A Quarkus application uses Amazon SQS, Amazon DynamoDB and Amazon Kinesis on [Floci](https://floci.io), a local AWS
emulator. No AWS account is needed. Each chapter has the version that breaks, the version that holds, and a test that
proves both.

> I am a maintainer of Floci. This is my own work: it is not an official Floci project, and it is not affiliated with or
> endorsed by AWS.

## The chapters

| Package | What goes wrong | What holds | Run it alone |
|---|---|---|---|
| `stock` | 50 customers buy at the same time. Each one reads the quantity, subtracts and writes it back, and most sales vanish | `AtomicStock`: an `UpdateItem` with a condition, so DynamoDB does the subtraction | `make test-stock` |
| `orders` | A worker sells the unit and dies before it deletes the message. SQS delivers the order again, and each delivery takes one more unit | `OncePerOrder`: the order id and the unit in one transaction | `make test-orders` |
| `clicks` | The shard iterator expires in the middle of a Kinesis stream. Restarting at `LATEST` skips records, at `TRIM_HORIZON` repeats them | `Restart.AFTER_LAST_READ`: continue after the last sequence number | `make test-clicks` |
| `retries` | 30% of the calls to a stream are throttled. The retries of the SDK hide the errors, and the slowest calls take more than a second | Measure the time of the calls, not only the errors | `make test-retries` |

## Where the faults come from

The first two chapters need no tool: a slow worker and customers at the same time are enough.

The other two use [AWS Fault Injection Service](https://docs.aws.amazon.com/fis/latest/userguide/fis-actions-reference.html)
(FIS). Floci runs its two Kinesis actions, so the same experiment that breaks a stream in an AWS account breaks one here:

- `aws:kinesis:stream-provisioned-throughput-exception`
- `aws:kinesis:stream-expired-iterator-exception`

`Faults` starts an experiment and gives it back as a resource, so the stream is repaired when the block ends:

```java
try (Fault _ = faults.expireIterators(stream.arn())) {
    assertThatExceptionOfType(ExpiredIteratorException.class).isThrownBy(() -> reader.read(10));
}
```

FIS has no Quarkus extension of its own. `quarkus-amazon-sdk` turns its client into a bean, and Dev Services connect it
to the same Floci as the others.

## Check your retry defaults

The AWS SDK for Java 2.58.0
[changed its default retry strategy](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/retry-strategy.html)
from `legacy` to `standard`:

| Client | Attempts before | Attempts now |
|---|---|---|
| Most services | 4 | 3 |
| DynamoDB | 9 | 4 |

The Quarkus platform 4.0.2.1 still brings the SDK 2.57.12, from before the change. This demo uses
`quarkus-amazon-services` 4.2.1, which brings the SDK 2.60.1, so an update of the extension alone can show errors that the
retries used to hide. `RetriesTest` reads the attempts from the clients and compares one try, the new default and the old
one. To choose instead of inheriting, set the strategy:

```properties
quarkus.kinesis.retry.mode=standard
quarkus.kinesis.retry.max-attempts=5
```

## Run it

Java 25 (`.sdkmanrc`) and Docker. Dev Services start `floci/floci:2.8.0` on a free port and stop it at the end.

```shell
make test
```

`StockTest` and `RetriesTest` print what they measured. The numbers change with the machine, so the tests only assert the
direction: fewer errors, more time.

## What this does not prove

An emulator on a laptop has no real latency, no limits of a real account, no production permissions and no zone that
fails. What the tests prove is that the code knows what to do when the error arrives. Before you rely on it, run the
same FIS experiments in an AWS account that you can afford to break.
