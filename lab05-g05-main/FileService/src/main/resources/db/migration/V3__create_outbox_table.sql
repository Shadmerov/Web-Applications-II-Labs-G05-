-- Create outbox table for Transactional Outbox Pattern
-- This ensures reliable event publishing with ACID guarantees

CREATE TABLE IF NOT EXISTS outbox_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_id UUID NOT NULL,
    aggregate_type VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    payload JSONB NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    processed_at TIMESTAMP,
    published_at TIMESTAMP
);

CREATE INDEX idx_outbox_created_at ON outbox_events(created_at) WHERE processed_at IS NULL;
CREATE INDEX idx_outbox_aggregate ON outbox_events(aggregate_id, aggregate_type);

COMMENT ON TABLE outbox_events IS 'Transactional outbox for reliable event publishing';
COMMENT ON COLUMN outbox_events.aggregate_id IS 'ID of the entity that triggered the event (e.g., file_id)';
COMMENT ON COLUMN outbox_events.aggregate_type IS 'Type of aggregate (e.g., File, Upload)';
COMMENT ON COLUMN outbox_events.event_type IS 'Type of event (e.g., FileUploadCompleted)';
COMMENT ON COLUMN outbox_events.payload IS 'JSON event payload';
COMMENT ON COLUMN outbox_events.processed_at IS 'When Debezium captured this event';
COMMENT ON COLUMN outbox_events.published_at IS 'When event was published to Kafka';
