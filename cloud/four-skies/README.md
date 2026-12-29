# cloud/four-skies

One domain, four clouds, no account. An expense receipts service in hexagonal architecture that runs on AWS, Azure,
Google Cloud and Oracle Cloud, tested against the four [Floci](https://floci.io) emulators.

It has two jobs:

- **Show ports and adapters under pressure.** The same domain and the same tests have to hold on four clouds that sign,
  refuse and lock in different ways.
- **Find gaps in the emulators.** One contract runs against the four. A test that passes on three clouds and fails on
  the fourth is a question worth asking.

## The modules

```
core       the domain and its ports, plain Java: no Quarkus, no SDK, not a single compile dependency
web        the REST entry point and the review worker, the same for every cloud
contract   what an adapter has to do, written once
aws        S3 and SQS adapters + application
azure      Blob Storage and Queue Storage adapters + application
gcp        Cloud Storage and Pub/Sub adapters + application
oci        Object Storage and Queue adapters + application
stage      a client without cloud credentials, with a page for the four applications side by side
```

The cloud is chosen when the application is built, so each one carries the SDK of its own cloud only. Dev Services are
off: the applications receive an endpoint, as they would in any environment.

## The port to the storage

`ReceiptStore` hands out permissions (`allowUpload`, `allowDownload`), writes once (`storeIfAbsent`), finds and deletes.
Where the clouds disagree, the port has to say so or the adapter has to hide it:

| | AWS | Azure | Google Cloud | Oracle Cloud |
|---|---|---|---|---|
| Who creates a signed URL | the client, no call | the client, no call | the client, no call | the service, one call for each URL |
| Extra header on the upload | none | `x-ms-blob-type` | none | none |
| Media type is part of the permission | yes | no | yes | no |
| Write of a file that exists | `412` | `409` | `412` | `412` |
| URL used for another object | `403 SignatureDoesNotMatch` | `403 AuthenticationFailed` | `403 SignatureDoesNotMatch` | `404 NotAuthorizedOrNotFound` |

This is why the port returns a `SignedRequest` (method, URL and headers) and not just a URL.

## The port to the queue

A submitted receipt waits for a worker that checks whether the file is what its media type says. `ReceiptJobs` has two
methods, `publish` and `take(lease)`. A `ReceiptJob` can be `done()` or go back with `giveBack()`. A worker that dies does
neither, and the job returns when its lease ends.

| | AWS | Azure | Google Cloud | Oracle Cloud |
|---|---|---|---|---|
| Service | SQS | Queue Storage | Pub/Sub, a topic with one subscription | Queue |
| Lease of one message | on the receive | on the receive | a second call, right after the pull | on the receive |
| Who sets a failing job aside | the redrive policy | **nobody**, the adapter moves it | the dead-letter policy, 5 attempts or more | the queue, by delivery count |
| Address of the queue | URL, by name | name | name | OCID, known after the creation |

The port promises what the four can keep: at least one delivery, in any order, and 5 attempts. This is why `Reviews`
keeps the first review of a receipt and ignores a second one.

`CrashingJobs` is a CDI decorator around the port. It loses the worker with a job in its hands, and neither the domain
nor an adapter knows that it exists.

## What the tests prove

`make test` runs the 12 tests of `ReceiptStoreContract` on each cloud. A signed request is sent with a plain HTTP
client, as a browser would, and a refusal only counts with an error code that the cloud documents:

- a file uploaded through a signed URL comes back byte for byte, and a stored file can be downloaded without credentials
- an expired permission is refused, for uploads and downloads
- the permission of one receipt does not reach another, an upload permission cannot read, and a download permission
  cannot write
- a stored file is not replaced, and exactly one of 16 concurrent writers wins
- a missing file is empty, and deleting twice is not an error

The 8 tests of `ReceiptJobsContract` do the same for the queue:

- a job is hidden while a worker has it, comes back when the lease ends, and at once when it is given back
- a finished job does not come back, and a job that failed 5 times is set aside, where the cloud itself counts it
- a worker that finishes too late breaks nothing
- 8 workers on 40 jobs lose none, and an empty queue answers in less than 5 seconds

| Emulator | Storage | Queue | Known gaps |
|---|---|---|---|
| floci 2.7.0 | 12 of 12 | 8 of 8 | |
| floci-az 0.20.0 | 12 of 12 | 8 of 8 | |
| floci-gcp 0.16.0 | 8 of 12 | 8 of 8 | the signature of a signed URL is not verified, as its documentation says: [floci-gcp#980](https://github.com/floci-io/floci-gcp/issues/980) |
| floci-oci 0.9.1 | 12 of 12 | 7 of 8 | concurrent calls on one queue can fail with `500` and leave the queue unreadable: [floci-oci#268](https://github.com/floci-io/floci-oci/issues/268) |

A known gap is a `@KnownGap` on the test class. The build stays green while the gap is there and **fails when the
emulator closes it**, so this table cannot go stale unnoticed. The exception is a race, which does not show up in every
run: its test is skipped on the pinned image and runs with another one, as in the second command below.

## Run it

Java 25 (`.sdkmanrc`) and Docker. The applications use the ports 8080 to 8084, the emulators 4566, 4577, 4588 and 4599.

```shell
make test                                    # the contract on the four clouds
make test-gcp IMAGE=floci/floci-gcp:latest   # the contract of one cloud against another release
make stage                                   # emulators, applications and the page at http://localhost:8080
make down                                    # stop the emulators
```

The page sends a receipt through the four clouds at once. "Crash the worker" loses the first worker and shows
each queue delivering the job again after 5 seconds. The last two buttons misuse a signed URL: three clouds refuse, and
the known gap of floci-gcp shows up in red. `http://localhost:8080/#hijack` starts a flight on its own.

Signature checks are off by default in some emulators. `compose.yaml` and the tests turn them on:
`FLOCI_AUTH_VALIDATE_SIGNATURES` for AWS and `FLOCI_AZ_PARITY=strict` for Azure.
