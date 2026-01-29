package com.controller

import com.dto.*
import com.entity.Upload
import com.model.UploadStatus
import com.repository.UploadRepository
import com.security.FileAccessService
import com.security.AuthenticationHelper
import com.storage.StorageService
import com.service.FileShareService
import com.client.UserServiceClient
import jakarta.validation.Valid
import org.slf4j.LoggerFactory
import org.springframework.security.access.prepost.PreAuthorize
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
    private val fileRepository: com.repository.FileRepository,
    private val fileAccessService: FileAccessService,
    private val authHelper: AuthenticationHelper,
    private val fileShareService: FileShareService,
    private val userServiceClient: UserServiceClient
) {
    private val logger = LoggerFactory.getLogger(FileController::class.java)

    /**
     * GET /api/v1/files
     * Get paginated list of files with sorting and filtering
     * Returns only files owned by the current user
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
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

        val currentUserId = authHelper.getCurrentUserId()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()
            
        val metadataPattern = "%\"ownerId\":\"$currentUserId\"%"

        // Parse sort parameter (format: "field,direction" or just "field")
        val sortFields = parseSort(sort)
        val pageable = PageRequest.of(page, size, sortFields)

        // Filter by status and/or content type
        val pageResult = when {
            status != null && contentType != null -> {
                // If status is DELETED, return empty page
                if (status == UploadStatus.DELETED) {
                    Page.empty(pageable)
                } else {
                    uploadRepository.findByOwnerIdAndStatusAndContentType(currentUserId, metadataPattern, status.name, contentType, pageable)
                }
            }
            status != null -> {
                // If status is DELETED, return empty page
                if (status == UploadStatus.DELETED) {
                    Page.empty(pageable)
                } else {
                    uploadRepository.findByOwnerIdAndStatus(currentUserId, metadataPattern, status.name, pageable)
                }
            }
            contentType != null -> {
                uploadRepository.findByOwnerIdAndContentType(currentUserId, metadataPattern, contentType, pageable)
            }
            else -> {
                uploadRepository.findAllByOwnerId(currentUserId, metadataPattern, pageable)
            }
        }

        // Convert to DTOs
        val fileListDTOs = pageResult.map { FileListDTO.fromEntity(it) }
        val response = FileListResponseDTO.fromPage(fileListDTOs)

        logger.info("Returned {} files (page {}/{})", fileListDTOs.numberOfElements, page, pageResult.totalPages)

        return ResponseEntity.ok(response)
    }

    /**
     * GET /api/v1/files/department
     * Get paginated list of files in the user's department
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @GetMapping("/department")
    fun listDepartmentFiles(
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
        @RequestParam(defaultValue = "createdAt,desc") sort: String
    ): ResponseEntity<FileListResponseDTO> {
        val currentUserId = authHelper.getCurrentUserId()
            ?: return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build()

        // Get user's department
        val user = try {
            userServiceClient.getUser(currentUserId)
        } catch (e: Exception) {
            logger.error("Failed to fetch user info", e)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }

        val department = user?.department
        if (department.isNullOrBlank()) {
            // User has no department, return empty list
            return ResponseEntity.ok(FileListResponseDTO(emptyList(), 0, 0, 0, 0, false, false))
        }

        val sortFields = parseSortJpa(sort)
        val pageable = PageRequest.of(page, size, sortFields)

        // Find uploads by department (excluding DELETED)
        val pageResult = uploadRepository.findByDepartmentAndStatusNot(department, UploadStatus.DELETED, pageable)

        // Fetch owner names
        val ownerNames = mutableMapOf<UUID, String>()
        pageResult.content.forEach { upload ->
            val ownerId = upload.file?.ownerId
            if (ownerId != null && !ownerNames.containsKey(ownerId)) {
                try {
                    val owner = userServiceClient.getUser(ownerId)
                    if (owner != null) {
                        ownerNames[ownerId] = owner.fullName
                    }
                } catch (e: Exception) {
                    logger.warn("Failed to fetch owner name for id: {}", ownerId)
                }
            }
        }

        val fileListDTOs = pageResult.map { upload ->
            val dto = FileListDTO.fromEntity(upload)
            upload.file?.ownerId?.let { dto.ownerName = ownerNames[it] }
            dto
        }
        val response = FileListResponseDTO.fromPage(fileListDTOs)

        return ResponseEntity.ok(response)
    }

    /**
     * GET /api/v1/files/{id}
     * Get metadata details for a single file
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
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

        // Enforce ACL: user must have read access to the file
        upload.file?.id?.let { fileAccessService.enforceReadAccess(it) }

        val dto = FileMetadataDTO.fromEntity(upload)

        logger.debug("Returned file metadata: id={}, filename={}", id, upload.filename)

        return ResponseEntity.ok(dto)
    }

    /**
     * PATCH /api/v1/files/{id}
     * Update file metadata (partial update)
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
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

        // Enforce ACL: user must have write access to the file
        upload.file?.id?.let { fileAccessService.enforceWriteAccess(it) }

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
    @PreAuthorize("hasAnyRole('admin', 'staff', 'manager')")
    @DeleteMapping("/{id}")
    fun deleteFile(@PathVariable id: UUID): ResponseEntity<Void> {
        logger.info("Delete file request: id={}", id)

        val upload = uploadRepository.findByIdOrNull(id)
            ?: return ResponseEntity.notFound().build()

        // Enforce ACL: user must have delete access (owner or admin only)
        upload.file?.id?.let { fileAccessService.enforceDeleteAccess(it) }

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

            // Check if this was the last upload for the file
            val fileId = upload.file?.id
            if (fileId != null) {
                // We need to flush to ensure the delete is visible to the subsequent query
                uploadRepository.flush()
                
                val remainingUpload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(fileId)
                if (remainingUpload == null) {
                    logger.info("No remaining uploads for file {}, deleting file entity and shares", fileId)
                    
                    val file = fileRepository.findByIdOrNull(fileId)
                    if (file != null) {
                        // 1. Delete shares
                        fileShareService.deleteAllShares(fileId)
                        
                        // 2. Delete file entity
                        fileRepository.delete(file)
                        logger.info("Deleted file entity: id={}", fileId)
                    }
                }
            }

            return ResponseEntity.noContent().build()
        } catch (e: Exception) {
            logger.error("Failed to delete file: id={}", id, e)
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build()
        }
    }

    /**
     * GET /api/v1/files/{id}/content
     * Get raw file content (for AI service)
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin', 'AI_WORKER')")
    @GetMapping("/{id}/content")
    fun getFileContent(@PathVariable id: UUID): ResponseEntity<InputStreamResource> {
        return downloadFileInternal(id)
    }

    /**
     * GET /api/v1/files/{id}/download
     * Download the file content
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @GetMapping("/{id}/download")
    fun downloadFile(@PathVariable id: UUID): ResponseEntity<InputStreamResource> {
        return downloadFileInternal(id)
    }

    /**
     * Internal method for file download/content
     */
    private fun downloadFileInternal(id: UUID): ResponseEntity<InputStreamResource> {
        logger.info("Download file request: id={}", id)

        var upload = uploadRepository.findByIdOrNull(id)

        // If not found by Upload ID, try to find by File ID (get latest version)
        if (upload == null) {
            val fileEntity = fileRepository.findByIdOrNull(id)
            if (fileEntity != null) {
                upload = uploadRepository.findFirstByFile_IdOrderByCreatedAtDesc(id)
            }
        }

        if (upload == null) {
            return ResponseEntity.notFound().build()
        }

        // Skip ACL check for AI_WORKER role (service-to-service call)
        val isAiWorker = try {
            org.springframework.security.core.context.SecurityContextHolder.getContext()
                .authentication?.authorities?.any { it.authority == "ROLE_AI_WORKER" } ?: false
        } catch (e: Exception) { false }
        
        if (!isAiWorker) {
            // Enforce ACL: user must have read access to the file
            upload.file?.id?.let { fileAccessService.enforceReadAccess(it) }
        }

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
     * Maps entity property names to database column names for native queries
     */
    private fun parseSort(sortParam: String): Sort {
        val parts = sortParam.split(",")
        val orders = mutableListOf<Sort.Order>()

        var i = 0
        while (i < parts.size) {
            var field = parts[i].trim()
            
            // Map property names to column names
            field = when (field) {
                "createdAt" -> "created_at"
                "updatedAt" -> "updated_at"
                "contentType" -> "content_type"
                "objectKey" -> "object_key"
                "totalOffset" -> "total_offset"
                "partCount" -> "part_count"
                "mergeMode" -> "merge_mode"
                else -> field
            }
            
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
            Sort.by(Sort.Direction.DESC, "created_at")
        } else {
            Sort.by(orders)
        }
    }

    private fun parseSortJpa(sortParam: String): Sort {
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

