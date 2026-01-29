package com.dto

import com.entity.Upload
import com.model.UploadStatus
import java.time.Instant
import java.util.UUID

/**
 * DTO for file metadata response
 */
data class FileMetadataDTO(
    val id: UUID,
    val fileId: UUID?,
    val filename: String,
    val contentType: String?,
    val size: Long,
    val status: UploadStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val completedAt: Instant?,
    val totalOffset: Long,
    val checksum: String?,
    val mergeMode: String?,
    val metadata: Map<String, String>?
) {
    companion object {
        fun fromEntity(upload: Upload): FileMetadataDTO {
            val id = upload.id ?: throw IllegalStateException("Upload ID is null")
            return FileMetadataDTO(
                id = id,
                fileId = upload.file?.id,
                filename = upload.filename,
                contentType = upload.contentType,
                size = upload.size,
                status = upload.status,
                createdAt = upload.createdAt,
                updatedAt = upload.updatedAt,
                completedAt = upload.completedAt,
                totalOffset = upload.totalOffset,
                checksum = upload.checksum,
                mergeMode = upload.mergeMode,
                metadata = upload.metadata
            )
        }
    }
}

