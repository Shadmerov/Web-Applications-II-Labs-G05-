package com.dto

import com.entity.FileShare
import com.entity.Upload
import com.model.SharePermission
import org.springframework.data.domain.Page
import java.util.UUID

/**
 * DTO for file share response
 */
data class FileShareDTO(
    val id: UUID,
    val fileId: UUID,
    val sharedWithUserId: UUID,
    val permission: SharePermission,
    val createdAt: java.time.Instant,
    val updatedAt: java.time.Instant,
    val fileName: String? = null,
    val contentType: String? = null,
    val size: Long? = null,
    val ownerId: UUID? = null,
    var ownerName: String? = null
) {
    companion object {
        fun fromEntity(share: FileShare, upload: Upload? = null): FileShareDTO {
            return FileShareDTO(
                id = share.id ?: throw IllegalStateException("Share ID is null"),
                fileId = share.file.id ?: throw IllegalStateException("File ID is null"),
                sharedWithUserId = share.sharedWithUserId,
                permission = share.permission,
                createdAt = share.createdAt,
                updatedAt = share.updatedAt,
                fileName = upload?.filename,
                contentType = upload?.contentType,
                size = upload?.size,
                ownerId = share.file.ownerId
            )
        }
    }
}

/**
 * DTO for sharing a file request
 */
data class ShareFileRequestDTO(
    val userId: UUID,
    val permission: SharePermission = SharePermission.READ
)

/**
 * DTO for paginated share list response
 */
data class FileShareListResponseDTO(
    val content: List<FileShareDTO>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val first: Boolean,
    val last: Boolean
) {
    companion object {
        fun fromPage(page: Page<FileShareDTO>): FileShareListResponseDTO {
            return FileShareListResponseDTO(
                content = page.content,
                page = page.number,
                size = page.size,
                totalElements = page.totalElements,
                totalPages = page.totalPages,
                first = page.isFirst,
                last = page.isLast
            )
        }
    }
}

