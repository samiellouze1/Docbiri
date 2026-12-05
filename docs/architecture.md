# Docbiri system architecture

This diagram describes the **proposed podcast speaker-reel MVP**. It is a
target design; these components and workflows are not implemented yet.

```mermaid
flowchart LR
    User[User]

    subgraph Client
        Web[Angular web app]
    end

    subgraph AWS
        API[Spring Boot API<br/>REST + OpenAPI]
        DB[(PostgreSQL<br/>job metadata and status)]
        Videos[(Amazon S3<br/>source videos and reels)]
        Queue[[Amazon SQS<br/>analysis and assembly jobs]]
        Worker[Python worker on ECS Fargate<br/>job orchestration + FFmpeg]
        Transcribe[Amazon Transcribe<br/>speaker-labeled transcription]
    end

    User --> Web
    Web -->|Create job / get upload URL| API
    API -->|Create job and update status| DB
    API -->|Presigned upload URL| Web
    Web -->|Upload source video| Videos
    Web -->|Confirm upload| API
    API -->|Enqueue analysis job| Queue

    Queue -->|Analysis job| Worker
    Worker -->|Read source video| Videos
    Worker -->|Submit audio for diarization<br/>and retrieve transcript| Transcribe
    Transcribe -->|Speaker labels and time ranges| Worker
    Worker -->|Save analysis status and speakers| DB

    Web -->|Get job status and speakers| API
    API --> DB
    Web -->|Select speaker| API
    API -->|Save selection and enqueue assembly job| Queue
    Queue -->|Assembly job| Worker
    Worker -->|Cut and join selected segments with FFmpeg| Videos
    Worker -->|Save completion status| DB
    Web -->|Request download URL| API
    API -->|Read job status| DB
    API -->|Presigned download URL| Web
    Web -->|Download finished reel| Videos
```

## Job flow

1. The user creates a job in the Angular app. The Spring Boot API records it in
   PostgreSQL and provides a presigned S3 upload URL.
2. The app uploads the source video to S3 and confirms the upload. The API then
   sends an analysis job to SQS. A Python worker running on ECS Fargate reads
   the video, uses Amazon Transcribe for speaker-labeled transcription, and
   records the available speakers.
3. The app displays the speakers. The user's selection is saved through the
   API, which queues an assembly job.
4. The worker uses FFmpeg to cut and join the selected speaker's segments,
   stores the resulting reel in S3, and marks the job complete.
5. The user gets a presigned URL to download the reel.

The API owns job coordination and status; the worker owns media processing.
The same job workflow can later be started by an automated event or schedule
without introducing a separate processing pipeline. YouTube publishing and the
volleyball workflow are outside this MVP.
