package com.dto

import com.entity.Upload
import com.model.UploadStatus
import java.time.Instant
import java.util.UUID

/**
 * Simplified DTO for file list view (lighter than full metadata)
 */
data class FileListDTO(
    val id: UUID,
    val filename: String,
    val contentType: String?,
    val size: Long,
    val status: UploadStatus,
    val createdAt: Instant,
    val completedAt: Instant?,
    var ownerName: String? = null
) {
    companion object {
        fun fromEntity(upload: Upload): FileListDTO {
            val id = upload.id ?: throw IllegalStateException("Upload ID is null")
            return FileListDTO(
                id = id,
                filename = upload.filename,
                contentType = upload.contentType,
                size = upload.size,
                status = upload.status,
                createdAt = upload.createdAt,
                completedAt = upload.completedAt
            )
        }
    }
}

