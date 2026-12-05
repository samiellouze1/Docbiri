# First vertical slice: speaker reel

Build one complete user feature: upload a podcast video, choose a detected
speaker, and download a video containing that speaker's segments. Keep the
source framing. This is the proposed design, not implemented functionality.

```mermaid
flowchart LR
    User[User] --> Web[Angular app]

    Web -->|Create job / poll status / choose speaker| API[Spring Boot REST API]
    API --> DB[(PostgreSQL<br/>job, speakers, timestamps)]
    API -->|Upload and download URLs| Web
    Web -->|Upload source / download reel| S3[(Amazon S3<br/>source, audio, transcript, reel)]
    API -->|Queue analysis or assembly| SQS[[Amazon SQS]]

    SQS --> Worker[Python worker<br/>FFmpeg]
    Worker -->|Read/write media artifacts| S3
    Worker -->|Submit extracted audio for diarization| Transcribe[Amazon Transcribe]
    Transcribe -->|Write speaker-labeled transcript| S3
    Worker -->|Save speakers, segments, and job status| DB
    Worker -->|Assemble selected segments with FFmpeg| S3
```

## What happens

1. The API creates an upload job and returns a presigned S3 URL. The browser
   uploads the video directly to S3, then confirms the upload.
2. The API queues analysis. The Python worker extracts audio with FFmpeg,
   stores it in S3, and starts Amazon Transcribe diarization. The worker reads
   the transcript from S3 and saves speaker labels and timestamps to
   PostgreSQL.
3. The app polls the API until speakers are ready, then submits the user's
   speaker selection.
4. The API saves the selection and queues assembly. The worker uses FFmpeg to
   cut and join that speaker's segments, writes the reel to S3, and updates the
   job status.
5. The app requests a presigned download URL and the user downloads the reel.

The API handles requests and job state; the worker handles long-running media
work. The queue keeps video processing out of web requests. Keep the initial
UI to upload, job status, speaker selection, and download.

## Scope

One podcast video and one selected speaker. No accounts, captions, vertical
reframing, volleyball detection, automated triggers, or publishing in this
slice.
