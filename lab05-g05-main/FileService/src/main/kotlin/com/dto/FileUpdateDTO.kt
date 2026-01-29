package com.dto

import jakarta.validation.constraints.Size

/**
 * DTO for updating file metadata
 */
data class FileUpdateDTO(
    @field:Size(max = 255, message = "Filename must not exceed 255 characters")
    val filename: String? = null,
    
    @field:Size(max = 100, message = "Content type must not exceed 100 characters")
    val contentType: String? = null
) {
    fun hasUpdates(): Boolean {
        return filename != null || contentType != null
    }
}

