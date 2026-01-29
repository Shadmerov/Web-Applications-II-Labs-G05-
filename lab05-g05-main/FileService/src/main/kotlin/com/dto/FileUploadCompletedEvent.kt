package com.dto

import java.util.UUID

/**
 * Event payload published to Kafka when a file version upload completes
 */
data class FileUploadCompletedEvent(
    val fileVersionId: UUID,
    val fileId: UUID,
    val ownerUserId: UUID,
    val filename: String,
    val contentType: String,
    val size: Long,
    val timestamp: Long = System.currentTimeMillis()
)
