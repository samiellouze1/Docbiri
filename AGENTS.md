# Project instructions

## Shared user-level context

Read `/Users/macbookpro/.config/opencode/AGENTS.md` for cross-project user
preferences and context, including links to the user's other projects. Apply
that guidance where relevant, while keeping Docbiri's architecture and
decisions specific to this file and the project's `ai-context/`.

## Project

Docbiri's MVP is a podcast speaker-reel workflow: upload one source video,
identify speakers, let the user choose one, and create a downloadable video
containing that speaker's segments. Preserve source framing; vertical social
formatting and captions are not part of the MVP.

The primary personal objective is to learn through building Docbiri and
demonstrate relevant skills on a CV to improve job-market opportunities.
Architectural recommendations should consider practical learning and
employability value alongside product fit, explain those tradeoffs, and avoid
adding complexity solely for technology exposure.

The proposed stack is Angular, Java/Spring Boot REST + OpenAPI, PostgreSQL, and
a Python worker using FFmpeg and pretrained speaker diarization. The application
must run locally without AWS and remain deployable with AWS. Define small
infrastructure contracts and select storage, job-dispatch, and diarization
adapters through explicit configuration. The selected job-queue direction is
RabbitMQ for local development and SQS for AWS. Initial storage choices include
filesystem or video-capable object storage, and diarization choices include a
local pretrained model or Transcribe. Additional storage providers can be
added through adapters; do not imply they are already supported. Spring owns
job state and persistence. Persist job transitions and dispatch intent
together using a transactional outbox, then publish asynchronously to the
configured queue. Delivery may be repeated, so Python workers must make stage
processing idempotent and report results through private API callbacks rather
than writing to PostgreSQL.
The API asks the selected storage adapter for provider-neutral
upload/download instructions; Angular follows them and confirms upload
completion, without choosing storage providers or sending presigned URLs to
the API. Persist provider-neutral media references and account for migration
when changing storage providers. Keep long-running work asynchronous in every
mode, fail fast when configured services are unavailable, and do not silently
fall back to local implementations. See `docs/configuration.md` and
`ai-context/overview.md` for configuration guidance. Do not describe proposed
components as implemented until they exist.

Volleyball analysis, automated event/schedule triggers, YouTube publishing,
context-aware clips, and fixed-duration output are future scope. Automated
triggers should eventually start the same backend workflows as the frontend.

## Repository

- `apps/web` is the Angular frontend workspace and currently contains a
  client-side demo using sample speaker data; it is not connected to a backend.
- `docs/architecture.md` is the human-readable MVP architecture.
- `ai-context/overview.md` contains concise implementation context.
- `pnpm-workspace.yaml` is retained for app workspaces; the former TypeScript/
  tRPC server scaffold has been removed.

As implementation is added, follow the conventions of each selected
technology, keep focused changes, and use the smallest relevant test/build
check. Avoid adding infrastructure or dependencies before the MVP needs them.
Keep durable project facts current in `ai-context/overview.md`; do not turn it
into a diary or present plans as implemented behavior.
