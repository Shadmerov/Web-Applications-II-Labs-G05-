package com.dto

/**
 * AI-generated metadata for a document
 */
data class AiMetadata(
    val summary: String,
    val tags: List<String>,
    val sensitivity: String
)

/**
 * Request to store AI metadata in FileService
 */
data class AiMetadataRequest(
    val summary: String,
    val tags: List<String>,
    val sensitivity: String,
    val processingStatus: String = "COMPLETED"
)
