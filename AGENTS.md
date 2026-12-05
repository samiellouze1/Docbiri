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

The proposed stack is Angular, Java/Spring Boot REST + OpenAPI, PostgreSQL,
Amazon S3, Amazon SQS, a Python worker on ECS Fargate using FFmpeg, and Amazon
Transcribe for speaker diarization. See `docs/architecture.md` for the current
proposed flow and job lifecycle. Do not describe proposed components as
implemented until they exist.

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
