CREATE TABLE reel_jobs (
    id UUID PRIMARY KEY,
    status VARCHAR(32) NOT NULL CHECK (status IN (
        'UPLOADING',
        'ANALYZING',
        'AWAITING_SELECTION',
        'ASSEMBLING',
        'COMPLETED',
        'FAILED'
    )),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    source_file_name VARCHAR(512) NOT NULL,
    source_content_type VARCHAR(255) NOT NULL,
    source_size_bytes BIGINT NOT NULL CHECK (source_size_bytes > 0),
    storage_provider VARCHAR(100) NOT NULL,
    source_object_key VARCHAR(1024) NOT NULL UNIQUE
);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_id UUID NOT NULL REFERENCES reel_jobs (id),
    event_type VARCHAR(100) NOT NULL,
    deduplication_key VARCHAR(200) NOT NULL UNIQUE,
    payload TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE,
    publish_attempts INTEGER NOT NULL DEFAULT 0 CHECK (publish_attempts >= 0)
);

CREATE INDEX outbox_events_publish_idx
    ON outbox_events (published_at, created_at);
