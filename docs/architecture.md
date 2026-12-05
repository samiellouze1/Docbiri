# First vertical slice: speaker reel

Build one complete user feature: upload a podcast video, choose a detected
speaker, and download a video containing that speaker's segments. Keep the
source framing.

![Selected local and AWS architecture for Docbiri](architecture.svg)

The SVG shows the selected target architecture, including local and AWS adapter
choices. The design is not fully implemented; see
[configuration.md](configuration.md) for configuration notes and constraints.

## What happens

1. The API creates an upload job and asks the configured storage adapter for a
   provider-neutral transfer plan. The browser follows it (through the API for
   local filesystem storage, or directly to object storage where supported),
   then confirms the upload.
2. The API commits the job state and dispatch intent to PostgreSQL in one
   transaction. The outbox publisher sends the work asynchronously to RabbitMQ
   locally or SQS on AWS.
3. The Python worker consumes the message, extracts audio with FFmpeg, runs the
   configured diarization adapter, and reports speaker labels and timestamps
   through a private API callback. Spring persists the result.
4. The app polls the API until speakers are ready, then submits the user's
   speaker selection.
5. The API saves the selection and dispatch intent atomically. The worker uses
   FFmpeg to cut and join that speaker's segments, stores the reel using the
   configured storage adapter, and reports completion to the API.
6. The app requests a provider-neutral download plan and the user downloads
   the reel.

The API handles requests and owns job state and persistence. It commits job
changes and queue-dispatch intent together in PostgreSQL, then publishes the
outbox messages asynchronously. The worker handles long-running media work and
reports results through private API callbacks rather than writing directly to
PostgreSQL. Queue delivery can be repeated, so the worker must make processing
idempotent. Keep the initial UI to upload, job status, speaker selection, and
download.

Queue delivery may happen more than once. The worker must make each stage
idempotent; retry only classified transient failures within a bounded limit.

## Scope

One podcast video and one selected speaker. No accounts, captions, vertical
reframing, volleyball detection, automated triggers, or publishing in this
slice.
