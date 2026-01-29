-- Create files table (logical file identity) - must be created first
CREATE TABLE IF NOT EXISTS files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id UUID NOT NULL,
    current_version_id UUID,
    department VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_file_owner ON files(owner_id);
CREATE INDEX IF NOT EXISTS idx_file_created_at ON files(created_at);
CREATE INDEX IF NOT EXISTS idx_file_department ON files(department);

-- Create file_versions table (immutable file snapshots)
CREATE TABLE IF NOT EXISTS file_versions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(255),
    size BIGINT NOT NULL,
    checksum VARCHAR(255),
    object_key VARCHAR(500) NOT NULL,
    bucket VARCHAR(255) NOT NULL,
    uploaded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_version_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    CONSTRAINT uq_file_version UNIQUE (file_id, version_number)
);

CREATE INDEX IF NOT EXISTS idx_file_version_file ON file_versions(file_id);
CREATE INDEX IF NOT EXISTS idx_file_version_version ON file_versions(file_id, version_number);

-- Add foreign key for current_version_id
ALTER TABLE files ADD CONSTRAINT fk_file_current_version 
    FOREIGN KEY (current_version_id) REFERENCES file_versions(id) ON DELETE SET NULL;

-- Create uploads table (temporary upload sessions)
CREATE TABLE IF NOT EXISTS uploads (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(255),
    size BIGINT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    bucket VARCHAR(255) NOT NULL,
    object_key VARCHAR(500),
    total_offset BIGINT NOT NULL DEFAULT 0,
    part_count INTEGER NOT NULL DEFAULT 0,
    merge_mode VARCHAR(50),
    checksum VARCHAR(255),
    metadata TEXT,
    file_id UUID,
    department VARCHAR(255),
    CONSTRAINT fk_upload_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_upload_status ON uploads(status);
CREATE INDEX IF NOT EXISTS idx_upload_file ON uploads(file_id);

-- Create file_shares table
CREATE TABLE IF NOT EXISTS file_shares (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id UUID NOT NULL,
    shared_with_user_id UUID NOT NULL,
    permission VARCHAR(50) NOT NULL DEFAULT 'READ',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_share_file FOREIGN KEY (file_id) REFERENCES files(id) ON DELETE CASCADE,
    CONSTRAINT uq_file_share UNIQUE (file_id, shared_with_user_id),
    CONSTRAINT check_permission CHECK (permission IN ('READ', 'WRITE'))
);

CREATE INDEX IF NOT EXISTS idx_file_share_file ON file_shares(file_id);
CREATE INDEX IF NOT EXISTS idx_file_share_user ON file_shares(shared_with_user_id);
CREATE UNIQUE INDEX IF NOT EXISTS idx_file_share_unique ON file_shares(file_id, shared_with_user_id);
