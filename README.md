# Docbiri

Docbiri is a project for turning videos into highlight reels made from
sequences in the original video.

## Planned workflows

- **Podcast clips:** identify the people speaking, let the user choose a
  speaker, and create a video containing that person's segments. Adding the
  question or conversational context can come later.
- **Volleyball highlights:** keep the sequences of play and remove interruptions
  such as timeouts and waits between points.

## How jobs can be started

A person can start a job through a frontend, or an event or schedule can start
one automatically. Both use the same backend workflows. The backend may run
on a server or in a serverless environment; these are deployment options, not
different product modes.

Results may be returned to the user or, in a future automated workflow,
published to YouTube. Automated publishing is not implemented yet.

## Project status

This is an early scaffold, not a working video-processing application. The
workspace currently has a minimal TypeScript/tRPC server setup; the `apps/web`
and `apps/ml` directories are planned but empty.

## Development

This repository uses pnpm workspaces. Install dependencies with:

```sh
pnpm install
```

Type-check the server with:

```sh
pnpm --filter server exec tsc --noEmit -p tsconfig.json
```

There are no working test or development scripts configured yet.

## AI context

See [ai-context/overview.md](ai-context/overview.md) for the project and system
context, [ai-context/diagram.html](ai-context/diagram.html) for a simple
visual overview, and [docs/architecture.md](docs/architecture.md) for the
proposed MVP architecture.
