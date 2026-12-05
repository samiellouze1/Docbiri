# Project instructions

## Shared user-level context

Read `/Users/macbookpro/.config/opencode/AGENTS.md` for cross-project user
preferences and context, including links to the user's other projects. Apply
that guidance where relevant, while keeping Docbiri's architecture, commands,
and decisions specific to this file and the project's `ai-context/`.

## Project

This repository is a pnpm workspace. The current application is `apps/server`, a
Node.js ES module written in TypeScript with tRPC and Zod.

Docbiri creates video highlight reels from source videos. Its planned
extraction workflows are:

- Podcast: identify speakers, let the user choose one, and create a video from
  that speaker's segments. Adding conversational context is a possible future
  enhancement, not part of the initial workflow.
- Volleyball: keep sequences of play and remove interruptions such as timeouts
  and waits between points.

The frontend and event/schedule automation are alternative ways to trigger the
same backend workflows. Server versus serverless (for example, Lambda) is a
deployment choice, not a separate product mode. Automated publishing to
YouTube is anticipated, but is not implemented. A fixed-duration volleyball
output padded with blanks is also a future idea, not current scope.

See `ai-context/overview.md` for the AI-oriented product and system context.
The project is an early scaffold: the web and ML app directories are currently
empty, and the server only contains its tRPC setup.

## Structure

- `apps/server/src/` contains server source code.
- `apps/web/` is the planned frontend workspace.
- `apps/ml/` is the planned video/ML processing workspace.
- `ai-context/` is optimized for AI retrieval and reasoning, not for human
  readability. Keep durable, implementation-relevant project context here as
  it grows.
- `apps/server/tsconfig.json` extends the root `tsconfig.base.json`.
- `pnpm-workspace.yaml` includes packages under `apps/*`.

## Commands

- Install dependencies: `pnpm install`
- Type-check the server: `pnpm --filter server exec tsc --noEmit -p tsconfig.json`

There are no configured development or build scripts yet. The current `test`
scripts are placeholders that intentionally exit with an error; do not treat
them as a working test suite.

## Conventions

- Follow the existing TypeScript and ESM patterns in the server package.
- Keep TypeScript strictness and workspace package boundaries intact.
- Prefer existing dependencies and patterns; avoid adding dependencies without
  need.
- Make focused changes and run the relevant type-check after editing TypeScript.
- When work reveals a valuable, reusable lesson that applies beyond the
  immediate change, update the relevant file in `ai-context/` so future AI
  work can use it. Prefer concise, verified guidance over speculative advice
  or a diary of one-off implementation details; keep current-state notes
  accurate and remove stale guidance.
