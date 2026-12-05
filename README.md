# Docbiri

Docbiri creates highlight reels by selecting sequences from source videos.

## MVP workflow

Upload one podcast video, identify its speakers, choose one, and create a
downloadable video containing that speaker's segments. The output preserves
the source framing; vertical social-video formatting is not in the MVP.

See [docs/architecture.md](docs/architecture.md) and its
[architecture diagram](docs/architecture.svg) for the MVP system design, and
[docs/configuration.md](docs/configuration.md) for the local and AWS
configuration options.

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
not upload, analyze, edit, or generate video, and is not connected to the API.

The Spring Boot API currently contains the reel-job lifecycle domain model:

```sh
mvn -f apps/api/pom.xml test
mvn -f apps/api/pom.xml spring-boot:run
```

The API does not yet expose workflow endpoints or persist jobs.

## AI context

See [ai-context/overview.md](ai-context/overview.md) for concise project
context and [ai-context/diagram.html](ai-context/diagram.html) for the
original generic trigger model.
