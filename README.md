# Docbiri

Docbiri creates highlight reels by selecting sequences from source videos.

## MVP workflow

Upload one podcast video, identify its speakers, choose one, and create a
downloadable video containing that speaker's segments. The output preserves
the source framing; vertical social-video formatting is not in the MVP.

See [docs/architecture.md](docs/architecture.md) for the MVP system design.

## Future scope

Volleyball highlights, automated event/schedule triggers, YouTube publishing,
captions, and vertical formatting are not part of the MVP.

## Development

Install dependencies and run the Angular demo:

```sh
pnpm install
pnpm dev:web
```

Build the frontend with `pnpm build:web`. The interactive frontend previews
the upload, speaker selection, and reel-ready states using sample data. It does
not upload, analyze, edit, or generate video; no backend is connected yet.

## AI context

See [ai-context/overview.md](ai-context/overview.md) for concise project
context, [ai-context/diagram.html](ai-context/diagram.html) for the original
generic trigger model, and [docs/architecture.md](docs/architecture.md) for
the MVP architecture.
