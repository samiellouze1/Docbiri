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

## Proposed architecture

- Angular frontend.
- Java/Spring Boot REST API with OpenAPI for job creation, state, speaker
  selection, and presigned URLs.
- PostgreSQL for job metadata, speaker labels, time ranges, and status.
- Amazon S3 for source videos and completed reels.
- Amazon SQS for asynchronous analysis and assembly jobs.
- Python worker on ECS Fargate using FFmpeg for media processing.
- Amazon Transcribe for speaker-labeled transcription/diarization.

See `../docs/architecture.md` for the user flow, component relationships, job
states, and scope boundaries. The architecture is proposed, not implemented.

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
- The repository retains its pnpm workspace setup and documentation.
- Do not describe planned behavior as already implemented.
