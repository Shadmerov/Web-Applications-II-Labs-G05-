package com.dto

import org.springframework.data.domain.Page

/**
 * Response wrapper for paginated file list
 */
data class FileListResponseDTO(
    val content: List<FileListDTO>,
    val totalElements: Long,
    val totalPages: Int,
    val currentPage: Int,
    val pageSize: Int,
    val hasNext: Boolean,
    val hasPrevious: Boolean
) {
    companion object {
        fun fromPage(page: Page<FileListDTO>): FileListResponseDTO {
            return FileListResponseDTO(
                content = page.content,
                totalElements = page.totalElements,
                totalPages = page.totalPages,
                currentPage = page.number,
                pageSize = page.size,
                hasNext = page.hasNext(),
                hasPrevious = page.hasPrevious()
            )
        }
    }
}

