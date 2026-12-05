# Local and AWS configurations

Docbiri's speaker-reel workflow should work without AWS and be deployable with
AWS. The workflow calls infrastructure contracts; explicit configuration
selects the adapters. These are proposed configurations, not implemented
behavior.

## Local development

```mermaid
flowchart LR
    Browser[Angular in browser] -->|HTTP: create job, upload, poll, choose speaker| API[Spring Boot API]
    Browser -->|Video upload and finished reel| API
    API -->|Local filesystem storage| Files[(Local data directory)]
    API -->|Write job state and outbox record atomically| DB
    API -->|Publish pending outbox messages| RabbitMQ[[RabbitMQ]]
    RabbitMQ --> Worker[Python worker on this machine]
    Worker -->|Read/write video and audio| Files
    Worker --> FFmpeg[FFmpeg]
    Worker --> Model[Pretrained local diarization model]
    Worker -->|Report results and status| API
```

In local mode, uploads and downloads pass through the API, media files stay in
a local data directory, and the API publishes work to RabbitMQ for a local
Python worker to consume asynchronously. Spring commits job state and the
corresponding outbox record in one PostgreSQL transaction; an asynchronous
publisher sends pending records to RabbitMQ. The worker reports results through
private API callbacks; Spring remains the owner of job state and PostgreSQL
writes. The worker uses FFmpeg and a ready-made diarization model; model
training is not part of the MVP. Running local mode requires RabbitMQ as well
as PostgreSQL.

## AWS deployment

```mermaid
flowchart LR
    Browser[Angular in browser] -->|Create job, poll, choose speaker| API[Spring Boot API]
    API -->|Commit job state + outbox atomically| DB[(PostgreSQL)]
    API -->|Presigned upload/download URL| Browser
    Browser -->|Upload source / download reel| S3[(Amazon S3)]
    API -->|Publish pending outbox messages| SQS[[Amazon SQS]]
    SQS --> Worker[Python worker]
    Worker -->|Read/write source, audio, transcript, reel| S3
    Worker -->|Speaker diarization| Transcribe[Amazon Transcribe]
    Worker -->|Report results and status| API
```

In AWS mode, the browser transfers large media files directly to and from S3
using short-lived presigned URLs. SQS dispatches asynchronous work to a Python
worker, and Amazon Transcribe provides speaker diarization. The worker reports
results to Spring through private API callbacks; it does not write directly to
PostgreSQL. Spring writes job state and dispatch intent atomically to
PostgreSQL, then publishes pending outbox messages to SQS.

## Provider-neutral upload and download

Selected design: the API response uses a provider-neutral transfer-plan shape;
the configured storage adapter supplies the target and required transfer
details.

The browser does not decide which storage provider is active and does not send
a presigned URL to the API. The API asks the configured storage adapter for
transfer instructions and returns them to the browser:

1. `POST /api/v1/reel-jobs` creates the job. The API asks the storage adapter
   for an upload target and returns it in the response.
2. The browser follows that target. It may `PUT` the file to an API endpoint
   (local filesystem, or a provider without browser-direct uploads), or upload
   directly to storage using a short-lived URL (such as an S3 presigned URL).
3. The browser calls `POST /api/v1/reel-jobs/{id}/source/complete`. The API
   verifies the object through the storage adapter, then starts analysis.
4. For download, the API similarly returns a provider-neutral download target:
   a local API route or a short-lived direct URL.

The adapter records the provider and object key as a stable media reference.
The browser only follows temporary transfer instructions; it does not store or
send provider-specific object keys as application state. A storage provider
that cannot accept direct browser transfers can still be used by streaming
through the API, at the cost of sending media through the API server.

## Adapter choices

| Contract | Local/development example | AWS example |
|---|---|---|
| Media storage | Local filesystem | Amazon S3 |
| Job dispatch | RabbitMQ | Amazon SQS |
| Speaker diarization | Pretrained local model | Amazon Transcribe |
| Job metadata | Local PostgreSQL | PostgreSQL, for example on a managed database |

Media storage is a provider contract, not a filesystem-or-S3 limit. Other
video-capable providers (for example, a network filesystem, S3-compatible
storage, Azure Blob Storage, or Google Cloud Storage) can be supported by
adding adapters. These are possible extensions, not currently implemented
providers.

Example configuration names (illustrative; exact property names are not yet
final):

```properties
# Local development
docbiri.storage=filesystem
docbiri.dispatcher=rabbitmq
docbiri.diarization=pretrained

# AWS deployment
docbiri.storage=s3
docbiri.dispatcher=sqs
docbiri.diarization=transcribe
```

The database remains PostgreSQL in both modes; its connection details vary by
environment.

Other useful configuration includes worker concurrency and temporary-work
location, processing timeouts and retry limits, accepted upload formats and
maximum size, and temporary-media retention. These settings tune operation
without changing the job workflow. Polling is enough for the first UI; alternate
notifications and triggers can wait.

RabbitMQ and SQS delivery should be treated as at-least-once. A worker may
receive a message again after a crash or lost acknowledgement, so each stage
must be idempotent. Retry only classified transient failures within a bounded
attempt limit; fail permanent errors immediately and surface unknown failures
without automatic retry.

The transactional outbox prevents a committed job transition from being
stranded if the application stops before publishing its queue message. The
outbox publisher can send a message more than once if it stops before marking
the record as published; workers must therefore handle duplicate delivery
safely.

## Configuration rules

- Select adapters explicitly at startup. Do not silently switch to a local
  adapter if an explicitly configured AWS service is unavailable.
- Store media references as a provider identifier plus an opaque object key,
  not as an absolute local path or expiring download URL. Changing providers
  requires migrating objects or retaining access to their original provider.
- Keep processing asynchronous in every mode; a web request must not wait for
  transcription or video assembly to finish.
- Keep Spring as the owner of job-state transitions and persistence. Workers
  consume queue messages and report outcomes through private API callbacks.
- Commit job-state changes and queue-dispatch intent in the same PostgreSQL
  transaction using an outbox; publish outbox records asynchronously.
- Preserve the same job lifecycle and worker-side processing workflow across
  modes.
- Not every possible mix of adapters is necessarily valid. For example, an
  SQS worker needs access to the media referenced by its job, and Amazon
  Transcribe needs audio accessible from S3. Validate supported combinations
  at startup and report configuration or service failures clearly.
- Keep contracts small and add an adapter only when the MVP needs it.
