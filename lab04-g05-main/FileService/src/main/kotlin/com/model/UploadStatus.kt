package com.model

/**
 * Enum representing the status of an upload
 */
enum class UploadStatus {
    /**
     * Upload created but no chunks uploaded yet
     */
    PENDING,
    
    /**
     * Chunks are being uploaded
     */
    UPLOADING,
    
    /**
     * Upload completed and merged
     */
    COMPLETED,
    
    /**
     * Upload failed due to error
     */
    FAILED,
    
    /**
     * Upload was deleted (soft delete)
     */
    DELETED
}

