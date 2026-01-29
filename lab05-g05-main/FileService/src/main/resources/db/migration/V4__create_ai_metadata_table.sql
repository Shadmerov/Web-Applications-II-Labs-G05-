-- Create AI metadata table for storing AI-generated summaries, tags, and sensitivity
CREATE TABLE IF NOT EXISTS file_ai_metadata (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_version_id UUID NOT NULL UNIQUE,
    file_id UUID NOT NULL,
    summary TEXT,
    tags TEXT,
    sensitivity VARCHAR(50),
    processing_status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    error_message TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_ai_metadata_file_version ON file_ai_metadata(file_version_id);
CREATE INDEX IF NOT EXISTS idx_ai_metadata_file ON file_ai_metadata(file_id);
CREATE INDEX IF NOT EXISTS idx_ai_metadata_status ON file_ai_metadata(processing_status);

COMMENT ON TABLE file_ai_metadata IS 'AI-generated metadata for file versions including summaries, tags, and sensitivity classification';
COMMENT ON COLUMN file_ai_metadata.processing_status IS 'Status: PENDING, PROCESSING, COMPLETED, FAILED';
COMMENT ON COLUMN file_ai_metadata.sensitivity IS 'Classification: PUBLIC, INTERNAL, CONFIDENTIAL, HIGHLY_CONFIDENTIAL';
