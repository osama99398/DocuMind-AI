CREATE TABLE IF NOT EXISTS audit_events (
    id UUID PRIMARY KEY,
    event_type VARCHAR(80) NOT NULL,
    actor_user_id UUID,
    actor_username VARCHAR(100),
    resource_type VARCHAR(80) NOT NULL,
    resource_id VARCHAR(120),
    details VARCHAR(4000),
    trace_id VARCHAR(100),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_events_created_at
    ON audit_events (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_events_event_type_created_at
    ON audit_events (event_type, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_events_actor_username_created_at
    ON audit_events (actor_username, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_events_resource_type_created_at
    ON audit_events (resource_type, created_at DESC);

