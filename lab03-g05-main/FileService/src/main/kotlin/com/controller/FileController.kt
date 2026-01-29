package com.controller

import com.dto.*
import com.entity.Upload
import com.model.UploadStatus
import com.repository.UploadRepository
import com.storage.StorageService
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.core.io.InputStreamResource
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for file metadata CRUD operations and download
 */
@RestController
@RequestMapping("/api/v1/files")
class FileController(
    private val uploadRepository: UploadRepository,
    private val storageService: StorageService,
    private val fileRepository: com.repository.FileRepository
) {
    private val logger = LoggerFactory.getLogger(FileController::class.java)

    /**
     * GET /api/v1/files
     * Get paginated list of files with sorting and filtering
     */
    @GetMapping
    fun listFiles(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "createdAt,desc") sort: String,
        @RequestParam(required = false) status: UploadStatus?,
        @RequestParam(required = false) contentType: String?
    ): ResponseEntity<FileListResponseDTO> {
        logger.debug(
            "List files request: page={}, size={}, sort={}, status={}, contentType={}",
            page, size, sort, status, contentType
        )

        // Parse sort parameter (format: "field,direction" or just "field")
        val sortFields = parseSort(sort)
        val pageable = PageRequest.of(page, size, sortFields)

        // Filter by status and/or content type
        // Note: Repository methods exclude DELETED status automatically
        val pageResult = when {
            status != null && contentType != null -> {
                // If status is DELETED, return empty page
                if (status == UploadStatus.DELETED) {
                    Page.empty(pageable)
                } else {
                    uploadRepository.findByStatusAndContentType(status, contentType, pageable)
                }
            }
            status != null -> {
                // If status is DELETED, return empty page
                if (status == UploadStatus.DELETED) {
                    Page.empty(pageable)
                } else {
                    uploadRepository.findByStatus(status, pageable)
                }
            }
            contentType != null -> {
                uploadRepository.findByContentTypeNotDeleted(contentType, pageable)
            }
            else -> {
                uploadRepository.findAllNotDeleted(pageable)
            }
        }

        // Convert to DTOs
        val fileListDTOs = pageResult.map { FileListDTO.fromEntity(it) }
        val response = FileListResponseDTO.fromPage(fileListDTOs)

        logger.info("Returned {} files (page {}/{})", fileListDTOs.numberOfElements, page, pageResult.totalPages)

        return ResponseEntity.ok(response)
    }

    /**
     * GET /api/v1/files/{id}
     * Get metadata details for a single file
     */
    @GetMapping("/{id}")
    fun getFile(@PathVariable id: UUID): ResponseEntity<FileMetadataDTO> {
        logger.debug("Get file request: id={}", id)


        // First try to find an Upload by the provided id (upload id)
        var upload = uploadRepository.findByIdOrNull(id)

        // If not found, try to treat the id as a File entity id and find the most recent upload linked to that file
        if (upload == null) {
            val fileEntity = fileRepository.findByIdOrNull(id)
            if (fileEntity != null) {
                upload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(id)
            }
        }

        if (upload == null) {
            return ResponseEntity.notFound().build()
        }

        val dto = FileMetadataDTO.fromEntity(upload)

        logger.debug("Returned file metadata: id={}, filename={}", id, upload.filename)

        return ResponseEntity.ok(dto)
    }

    /**
     * PATCH /api/v1/files/{id}
     * Update file metadata (partial update)
     */
    @PatchMapping("/{id}")
    fun updateFile(
        @PathVariable id: UUID,
        @Valid @RequestBody updateDTO: FileUpdateDTO
    ): ResponseEntity<FileMetadataDTO> {
        logger.info("Update file request: id={}, updateDTO={}", id, updateDTO)

        if (!updateDTO.hasUpdates()) {
            return ResponseEntity.badRequest().build()
        }

        val upload = uploadRepository.findByIdOrNull(id)
            ?: return ResponseEntity.notFound().build()

        // Update fields if provided
        updateDTO.filename?.let { upload.filename = it }
        updateDTO.contentType?.let { upload.contentType = it }

        val savedUpload = uploadRepository.save(upload)
        val dto = FileMetadataDTO.fromEntity(savedUpload)

        logger.info("Updated file: id={}, filename={}", id, savedUpload.filename)

        return ResponseEntity.ok(dto)
    }

    /**
     * DELETE /api/v1/files/{id}
     * Delete a file (hard delete - removes from database and MinIO)
     */
    @DeleteMapping("/{id}")
    fun deleteFile(@PathVariable id: UUID): ResponseEntity<Void> {
        logger.info("Delete file request: id={}", id)

        val upload = uploadRepository.findByIdOrNull(id)
            ?: return ResponseEntity.notFound().build()

        try {
            // Delete from MinIO
            if (upload.objectKey != null) {
                try {
                    storageService.deleteObject(upload.bucket, upload.objectKey!!)
                    logger.debug("Deleted object from MinIO: {}", upload.objectKey)
                } catch (e: Exception) {
                    logger.warn("Failed to delete object from MinIO: {}", upload.objectKey, e)
                }
            }

            // Delete temporary parts if any
            for (index in 0 until upload.partCount) {
                val partKey = storageService.generatePartKey(id, index)
                try {
                    if (storageService.objectExists(upload.bucket, partKey)) {
                        storageService.deleteObject(upload.bucket, partKey)
                        logger.debug("Deleted part: {}", partKey)
                    }
                } catch (e: Exception) {
                    logger.warn("Failed to delete part: {}", partKey, e)
                }
            }

            // Delete from database
            uploadRepository.delete(upload)

            logger.info("Deleted file: id={}", id)

            return ResponseEntity.noContent().build()
        } catch (e: Exception) {
            logger.error("Failed to delete file: id={}", id, e)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }
    }

    /**
     * GET /api/v1/files/{id}/download
     * Download the file content
     */
    @GetMapping("/{id}/download")
    fun downloadFile(@PathVariable id: UUID): ResponseEntity<InputStreamResource> {
        logger.info("Download file request: id={}", id)

        val upload = uploadRepository.findByIdOrNull(id)
            ?: return ResponseEntity.notFound().build()

        // Check if upload is completed
        if (upload.status != UploadStatus.COMPLETED) {
            logger.warn("Download request for incomplete upload: id={}, status={}", id, upload.status)
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build()
        }

        // Check if object key exists
        if (upload.objectKey == null) {
            logger.error("Download request for upload without object key: id={}", id)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }

        try {
            // Get file stream from MinIO
            val inputStream = storageService.getObject(upload.bucket, upload.objectKey!!)
            val filename = upload.filename
            val contentType = upload.contentType ?: "application/octet-stream"

            logger.info("Streaming file download: id={}, filename={}, size={}", id, filename, upload.size)

            return ResponseEntity
                .ok()
                .header("Content-Type", contentType)
                .header("Content-Disposition", "attachment; filename=\"$filename\"")
                .header("Content-Length", upload.size.toString())
                .body(InputStreamResource(inputStream))
        } catch (e: Exception) {
            logger.error("Failed to download file: id={}", id, e)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }
    }

    /**
     * Parses sort parameter into Sort object
     * Format: "field,direction" or just "field" (defaults to ASC)
     * Multiple sorts: "field1,desc,field2,asc"
     */
    private fun parseSort(sortParam: String): Sort {
        val parts = sortParam.split(",")
        val orders = mutableListOf<Sort.Order>()

        var i = 0
        while (i < parts.size) {
            val field = parts[i].trim()
            val direction = if (i + 1 < parts.size) {
                try {
                    Sort.Direction.fromString(parts[i + 1].trim())
                } catch (e: Exception) {
                    Sort.Direction.ASC
                }.also { i++ }
            } else {
                Sort.Direction.ASC
            }
            orders.add(Sort.Order(direction, field))
            i++
        }

        return if (orders.isEmpty()) {
            Sort.by(Sort.Direction.DESC, "createdAt")
        } else {
            Sort.by(orders)
        }
    }
}

