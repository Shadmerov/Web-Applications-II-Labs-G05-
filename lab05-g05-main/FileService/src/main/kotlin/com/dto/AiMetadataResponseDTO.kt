package com.dto

import java.time.Instant
import java.util.UUID

/**
 * DTO for AI metadata responses
 */
data class AiMetadataResponseDTO(
    val id: UUID,
    val fileVersionId: UUID,
    val fileId: UUID,
    val summary: String?,
    val tags: List<String>,
    val sensitivity: String?,
    val processingStatus: String,
    val errorMessage: String?,
    val createdAt: Instant,
    val updatedAt: Instant
)
