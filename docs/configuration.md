# Local and AWS configurations

Docbiri's speaker-reel workflow should work without AWS and be deployable with
AWS. The workflow calls infrastructure contracts; explicit configuration
selects the adapters. These diagrams describe the target configurations. The
initial API slice is implemented with PostgreSQL and a local S3-compatible
object store; the outbox publisher, worker, RabbitMQ, and AWS integrations are
not implemented yet.

## Local development

```mermaid
flowchart LR
    Browser[Angular in browser] -->|Create job, poll, choose speaker, confirm upload| API[Spring Boot API]
    API -->|Direct transfer instructions| Browser
    Browser -->|Direct upload and download| Store[(Disk-backed local object storage)]
    API -->|Write job state and outbox record atomically| DB
    API -->|Publish pending outbox messages| RabbitMQ[[RabbitMQ]]
    RabbitMQ --> Worker[Python worker on this machine]
    Worker -->|Read/write video and audio| Store
    Worker --> FFmpeg[FFmpeg]
    Worker --> Model[Pretrained local diarization model]
    Worker -->|Report results and status| API
```

For the implemented local API slice, start its dependencies with
`docker compose up -d postgres object-storage`, then run the Spring API from
the host. The API creates the local bucket if needed and configures its CORS
origin from `DOCBIRI_STORAGE_CORS_ALLOWED_ORIGINS`. The Compose credentials
and application defaults are for loopback-only development; override them for
any shared or deployed environment.

In the target local mode, Angular uploads and downloads directly to a
self-hosted object-storage service backed by a standard disk (SeaweedFS in the
local Compose setup). The API issues temporary transfer
instructions and verifies uploaded media; video bytes do not pass through the
API. The storage endpoint must be reachable by the browser and configured for
the app's CORS origin. Spring commits job state and the corresponding outbox
record in one PostgreSQL transaction. An outbox publisher will send pending
records to RabbitMQ for a local Python worker; that publisher and worker are
not implemented yet. The worker is intended to use FFmpeg and a ready-made
diarization model; model training is not part of the MVP. The full local target
requires the object-storage service, RabbitMQ, and PostgreSQL.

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

Selected design: all media uploads and downloads happen directly between the
browser and the configured storage service. The API response uses a
provider-neutral transfer-plan shape; the configured storage adapter supplies
the target and required transfer details.

The browser does not decide which storage provider is active and does not send
a presigned URL or storage object key to the API. The API asks the configured
storage adapter for transfer instructions and returns them to the browser:

1. `POST /api/v1/reel-jobs` creates the job. The API asks the storage adapter
   for an upload target and returns it in the response.
2. The browser uploads directly to the returned target using the supplied
   method and headers. The target may be a short-lived URL, such as an S3
   presigned URL.
3. The browser calls `POST /api/v1/reel-jobs/{id}/source/complete`. The API
   verifies the object through the storage adapter, then starts analysis.
4. For download, the API similarly returns a provider-neutral, direct
   download target.

The adapter records the provider and object key as a stable media reference.
The browser only follows temporary transfer instructions; it does not store or
send provider-specific object keys as application state. Configured storage
must support direct browser transfers. A provider that cannot provide
browser-accessible upload and download targets is outside this initial design;
the API does not proxy media bytes.

## Adapter choices

| Contract | Local/development example | AWS example |
|---|---|---|
| Media storage | Self-hosted S3-compatible storage backed by disk (SeaweedFS) | Amazon S3 |
| Job dispatch | RabbitMQ | Amazon SQS |
| Speaker diarization | Pretrained local model | Amazon Transcribe |
| Job metadata | Local PostgreSQL | PostgreSQL, for example on a managed database |

Media storage is a provider contract, not a filesystem-or-S3 limit. Other
providers (for example, S3-compatible storage, Azure Blob Storage, or Google
Cloud Storage) can be supported by adding adapters when they can issue
browser-usable direct upload and download instructions. A plain network share
is not directly accessible to a browser; using one would require a separate
storage gateway. These are possible extensions, not currently implemented
providers.

The implemented local API defaults are in
`apps/api/src/main/resources/application.yml`. Override them with environment
variables when needed:

```properties
DOCBIRI_STORAGE_PROVIDER=s3-compatible
DOCBIRI_STORAGE_ENDPOINT=http://localhost:8333
DOCBIRI_STORAGE_SERVICE_ENDPOINT=http://localhost:8333
DOCBIRI_STORAGE_BUCKET=docbiri-media
DOCBIRI_STORAGE_CORS_ALLOWED_ORIGINS=http://localhost:4200
DOCBIRI_UPLOAD_MAX_SIZE_BYTES=2147483648
```

`DOCBIRI_STORAGE_ENDPOINT` is embedded in the signed URL and must be reachable
from the browser. SeaweedFS exposes its S3 endpoint on port `8333`.
`DOCBIRI_STORAGE_SERVICE_ENDPOINT` is used by Spring for
server-side object checks; it may be an internal hostname when the API runs in
a container. Keep the two values the same for the documented host-based local
setup. The local object-store credentials and database password also have
loopback-only development defaults in `application.yml` and `compose.yaml`;
override them outside local development.

The S3-compatible local adapter is implemented. Amazon S3, RabbitMQ/SQS
dispatch, and the worker configuration remain target designs and are not yet
implemented in the application.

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
- Require the selected storage adapter to issue browser-direct upload and
  download instructions. Do not proxy media bytes through the API. For local
  development, the object-storage service must be reachable from the browser,
  persist data on disk, and allow the configured frontend origin through CORS.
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
