# Docbiri AI context

This file is concise, implementation-oriented context for AI coding assistants.
For a human-facing introduction, see the root `README.md`.

## Product goal

Create a highlight reel by selecting sequences from a source video. The output
is video assembled from the original, not a text summary.

## MVP workflow

1. Accept one podcast source video.
2. Identify speakers and their time ranges.
3. Let the user choose one speaker.
4. Extract and assemble that speaker's segments into a downloadable video.

Preserve the source framing and audio/video characteristics. TikTok-style
vertical crops, captions, and short-form duration limits are not part of the
MVP. Context such as the question being answered is a possible later
enhancement.

## Proposed architecture and configuration

The application must run locally without an AWS account and remain deployable
with AWS. Keep the product workflow independent of infrastructure by defining
small contracts and selecting their implementations through explicit
configuration (ports and adapters):

- Angular frontend.
- Java/Spring Boot REST API with OpenAPI for job creation, state, speaker
  selection, and upload/download access.
- PostgreSQL for job metadata, speaker labels, time ranges, and status. Local
  development can use a local PostgreSQL instance; deployment can point to a
  hosted PostgreSQL instance.
- Media storage contract for video-capable providers. Initial adapters may use
  local filesystem and Amazon S3; compatible network filesystems, S3-compatible
  stores, Azure Blob Storage, or Google Cloud Storage can be added with their
  own adapters when needed. The local adapter transfers through the app;
  object-store adapters may provide short-lived direct-upload/download URLs.
  Selected upload boundary: the API asks the configured adapter for a
  provider-neutral transfer plan and returns it to Angular using a stable
  response shape. The plan may direct Angular to an API upload endpoint (e.g.
  local filesystem) or to a short-lived direct-upload URL (e.g. object
  storage), then Angular confirms completion with the API. Angular never
  selects providers or sends a presigned URL to the API. Persist opaque media
  references (provider and object key), not local paths or expiring URLs.
  Changing providers requires migration or retaining access to the old
  provider.
- Job dispatch contract: RabbitMQ for local development and Amazon SQS for
  AWS. Spring owns job state and persistence. Save job transitions and dispatch
  intent together using a transactional outbox, then publish asynchronously.
  Python workers consume messages and report results through private Spring
  API callbacks rather than writing to PostgreSQL. Delivery is at-least-once,
  so processing stages need idempotency. Processing remains asynchronous in
  both modes; do not perform long video work inside an HTTP request.
- Python media worker using FFmpeg. Use the same processing workflow for local
  and queued execution.
- Speaker-diarization contract: a pretrained model running locally or Amazon
  Transcribe when configured. Model training is not part of the MVP.

Select local or AWS adapters explicitly in configuration and validate the
selected setup at startup. Do not silently fall back to local storage or
processing when a configured AWS service is unavailable. Add only the
provider combinations the application needs; keep contracts small and avoid
premature abstraction.

Other configuration concerns to consider:

- PostgreSQL connection and credentials vary by environment; keep PostgreSQL
  as the database choice unless a real requirement justifies another database
  adapter.
- Worker concurrency, temporary-work directory, processing timeouts, and
  retry limits are operational settings, not separate business workflows.
- The selected retry policy is bounded retries for classified transient
  failures only. Permanent failures fail immediately; unknown failures are
  surfaced without automatic retry until classified. Processing stages must
  be idempotent before retries are implemented.
- The transactional outbox is a selected design, not yet implemented. The
  exact publisher mechanism remains undecided.
- Maximum upload size, accepted formats, and temporary-media retention are
  product/operational limits that can be configured without changing providers.
- Polling is sufficient for the initial UI. Event-based notifications and
  alternate job triggers can be added later without changing the job workflow.
- Do not make every video-processing option, auth provider, or deployment
  target pluggable in the MVP. Add a contract when a concrete second
  implementation is required.

See `../docs/architecture.svg` for the selected local/AWS target architecture,
`../docs/architecture.md` for the workflow narrative, and
`../docs/configuration.md` for deployment and adapter guidance. These describe
the target design; queue, storage, and worker integrations are not all
implemented.

## Future workflows and triggers

- Volleyball highlights and automated event/schedule triggers are future work.
- Frontend requests and automated triggers should start the same backend job
  workflow, not separate extraction pipelines.
- YouTube publishing is anticipated for automated jobs but is not implemented.

## Current repository state

- The previous TypeScript/tRPC scaffold was removed before MVP implementation.
- `apps/web` contains an Angular client-side prototype for upload, simulated
  analysis, sample speaker selection, and a clearly labeled reel-ready state.
- The frontend does not upload or process video and is not connected to a
  backend.
- `apps/api` is a Java 21 / Spring Boot application. It currently implements
  and tests the server-owned reel-job lifecycle (`UPLOADING`, `ANALYZING`,
  `AWAITING_SELECTION`, `ASSEMBLING`, `COMPLETED`, `FAILED`) in memory only;
  there are no workflow endpoints or persistence yet.
- RabbitMQ locally and SQS in AWS are the selected queue backends, but neither
  queue integration nor a Python worker is implemented yet.
- The retry policy is decided but not yet implemented.
- No AWS account is currently required or assumed for development.
- The repository retains its pnpm workspace setup and documentation.
- Do not describe planned behavior as already implemented.
