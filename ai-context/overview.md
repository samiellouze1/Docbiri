# Docbiri AI context

This file is concise, implementation-oriented context for AI coding assistants.
For a human-facing introduction and development instructions, see the root
`README.md`.

## Product goal

Create a highlight reel by selecting sequences from a source video. The output
is video assembled from the original, not a text summary.

## Workflows

### Podcast speaker reel

1. Accept a source video.
2. Identify the speakers.
3. Present the available speakers for the user to choose from.
4. Extract and assemble the chosen speaker's segments.

Keep the initial workflow focused on speaker recognition and cutting. Context
such as the question being answered is a possible later enhancement.

### Volleyball play reel

Accept a volleyball game video and extract sequences of play, excluding
interruptions such as timeouts and waits for serves or between points.

A fixed one-hour output completed with blank footage is a future option, not
part of the current scope.

## Trigger and deployment model

Frontend requests and automated channel events or schedules are alternative
triggers for the same backend workflows. Do not model these as separate product
modes or implement separate extraction pipelines for them without a clear need.

The backend should be deployable as a long-running server or in serverless
environments such as AWS Lambda. Prefer separating job orchestration and video
processing from any one trigger or hosting environment.

Automated publishing to YouTube is anticipated for event- or schedule-triggered
jobs, but is not implemented. Results may also be returned to the user.

## Current repository state

- pnpm monorepo with packages under `apps/*`.
- `apps/server` is a Node.js ES module using TypeScript, tRPC, and Zod.
- `apps/server/src/trpc.ts` only exports the base tRPC router and public
  procedure.
- `apps/web` and `apps/ml` currently have no source files.
- There is no implemented video download, transcription, diarization,
  extraction, encoding, scheduling, or publishing pipeline.
- Do not describe planned behavior as already implemented.

See `diagram.html` for a compact visual model of triggers, backend, and results.
