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

