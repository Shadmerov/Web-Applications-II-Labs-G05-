package com.model

import java.time.Instant

/**
 * Represents metadata and state for a TUS upload session
 */
data class UploadInfo(
    val id: String,
    val uploadLength: Long,
    var offset: Long = 0,
    val metadata: Map<String, String>? = null,
    val createdAt: Instant = Instant.now(),
    var lastAccessedAt: Instant = Instant.now(),
    var isComplete: Boolean = false
) {
    /**
     * Updates the offset after a successful chunk upload
     */
    fun updateOffset(bytesWritten: Int): Long {
        offset += bytesWritten
        lastAccessedAt = Instant.now()
        
        if (offset >= uploadLength) {
            isComplete = true
        }
        
        return offset
    }
    
    /**
     * Parses Upload-Metadata header format
     * Format: key1 base64value1,key2 base64value2
     */
    companion object {
        fun parseMetadata(metadataHeader: String?): Map<String, String>? {
            if (metadataHeader.isNullOrBlank()) return null
            
            return try {
                metadataHeader.split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .associate { pair ->
                        val parts = pair.split(" ", limit = 2)
                        val key = parts[0]
                        val value = if (parts.size > 1) {
                            String(java.util.Base64.getDecoder().decode(parts[1]))
                        } else {
                            ""
                        }
                        key to value
                    }
            } catch (e: Exception) {
                null
            }
        }
    }
}

