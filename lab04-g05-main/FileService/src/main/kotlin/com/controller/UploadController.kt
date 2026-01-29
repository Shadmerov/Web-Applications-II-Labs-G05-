package com.controller

import com.entity.Upload
import com.exception.*
import com.model.UploadInfo
import com.service.UploadService
import com.storage.StorageService
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.core.io.InputStreamResource
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.io.IOException
import java.util.UUID

/**
 * REST Controller implementing TUS protocol endpoints
 * Supports: OPTIONS, POST, HEAD, PATCH, DELETE
 */
@RestController
@RequestMapping("/uploads")
class UploadController(
    private val uploadService: UploadService,
    private val storageService: StorageService,
    @Value("\${tus.supported-version:1.0.0}") private val tusVersion: String,
    @Value("\${tus.supported-extensions:creation,termination}") private val tusExtensions: String,
    @Value("\${tus.max-upload-size:104857600}") private val maxUploadSize: Long
) {
    private val logger = LoggerFactory.getLogger(UploadController::class.java)

    companion object {
        private const val REQUIRED_TUS_VERSION = "1.0.0"
        private const val CONTENT_TYPE_OFFSET_STREAM = "application/offset+octet-stream"
    }

    /**
     * OPTIONS /uploads
     * Capability discovery endpoint - returns supported TUS versions and extensions
     */
    @RequestMapping(method = [RequestMethod.OPTIONS], value = ["", "/"])
    fun options(): ResponseEntity<Void> {
        logger.debug("OPTIONS request received for capability discovery")

        return ResponseEntity
            .ok()
            .header("Tus-Resumable", tusVersion)
            .header("Tus-Version", tusVersion)
            .header("Tus-Extension", tusExtensions)
            .header("Tus-Max-Size", maxUploadSize.toString())
            .header("Access-Control-Allow-Methods", "POST,HEAD,PATCH,DELETE,OPTIONS")
            .header("Access-Control-Allow-Headers", 
                "Upload-Offset,Upload-Length,Tus-Resumable,Upload-Metadata,Content-Type,Authorization")
            .header("Access-Control-Expose-Headers", 
                "Upload-Offset,Location,Upload-Length,Tus-Version,Tus-Resumable,Tus-Extension,Tus-Max-Size")
            .header("Access-Control-Max-Age", "86400")
            .build()
    }

    /**
     * POST /uploads
     * Creates a new upload resource (creation extension)
     */
    @PreAuthorize("hasAnyRole('staff', 'manager', 'admin')")
    @PostMapping("", "/")
    fun createUpload(
        @RequestHeader(value = "Tus-Resumable", required = false) tusResumable: String?,
        @RequestHeader(value = "Upload-Length", required = false) uploadLength: String?,
        @RequestHeader(value = "Upload-Metadata", required = false) uploadMetadata: String?,
        request: HttpServletRequest
    ): ResponseEntity<Void> {
        logger.info("POST request received - Creating new upload")

        // Validate Tus-Resumable header
        validateTusVersion(tusResumable)

        // Validate Upload-Length header
        if (uploadLength.isNullOrBlank()) {
            throw MissingHeaderException("Upload-Length")
        }

        val length = try {
            uploadLength.toLong()
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException("Invalid Upload-Length header: must be a valid number")
        }

        // Parse metadata if provided
        val metadata = try {
            UploadInfo.parseMetadata(uploadMetadata)
        } catch (e: Exception) {
            logger.error("Failed to parse metadata: $uploadMetadata", e)
            throw IllegalArgumentException("Invalid Upload-Metadata format: ${e.message}")
        }

        // Create upload (returns UUID)
        val uploadId = try {
            uploadService.createUpload(length, metadata)
        } catch (e: Exception) {
            logger.error("Failed to create upload: length=$length, metadata=$metadata", e)
            throw e // Re-throw to let exception handler process it
        }

        // Build Location URL (UUID as string)
        val locationUrl = buildLocationUrl(request, uploadId.toString())

        logger.info("Upload created successfully: id=$uploadId, length=$length")

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .header("Location", locationUrl)
            .header("Tus-Resumable", tusVersion)
            .header("Upload-Offset", "0")
            .build()
    }

    /**
     * HEAD /uploads/{id}
     * Returns current offset and metadata for an upload
     */
    @RequestMapping(method = [RequestMethod.HEAD], value = ["/{id}"])
    fun getUploadInfo(
        @PathVariable id: String,
        @RequestHeader(value = "Tus-Resumable", required = false) tusResumable: String?
    ): ResponseEntity<Void> {
        logger.debug("HEAD request received for upload: $id")

        // Validate Tus-Resumable header
        validateTusVersion(tusResumable)

        // Parse UUID from path
        val uploadId = try {
            UUID.fromString(id)
        } catch (e: IllegalArgumentException) {
            throw UploadNotFoundException("Invalid upload ID format: $id")
        }

        // Get upload info from database
        val upload = uploadService.getUploadOrThrow(uploadId)

        logger.debug("Upload info retrieved: id=$id, offset=${upload.totalOffset}, length=${upload.size}")

        return ResponseEntity
            .ok()
            .header("Upload-Offset", upload.totalOffset.toString())
            .header("Upload-Length", upload.size.toString())
            .header("Tus-Resumable", tusVersion)
            .header("Cache-Control", "no-store")
            .build()
    }

    /**
     * PATCH /uploads/{id}
     * Appends a chunk of data to an upload
     */
    @PatchMapping("/{id}")
    fun uploadChunk(
        @PathVariable id: String,
        @RequestHeader(value = "Tus-Resumable", required = false) tusResumable: String?,
        @RequestHeader(value = "Upload-Offset", required = false) uploadOffset: String?,
        @RequestHeader(value = "Content-Type", required = false) contentType: String?,
        request: HttpServletRequest
    ): ResponseEntity<Void> {
        logger.info("PATCH request received for upload: $id")

        // Validate Tus-Resumable header
        validateTusVersion(tusResumable)

        // Validate Upload-Offset header
        if (uploadOffset.isNullOrBlank()) {
            throw MissingHeaderException("Upload-Offset")
        }

        val offset = try {
            uploadOffset.toLong()
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException("Invalid Upload-Offset header: must be a valid number")
        }

        // Validate Content-Type
        if (contentType == null || !contentType.startsWith(CONTENT_TYPE_OFFSET_STREAM)) {
            throw InvalidContentTypeException(
                "Content-Type must be '$CONTENT_TYPE_OFFSET_STREAM', got: $contentType"
            )
        }

        // Parse UUID from path
        val uploadId = try {
            UUID.fromString(id)
        } catch (e: IllegalArgumentException) {
            throw UploadNotFoundException("Invalid upload ID format: $id")
        }

        // Read chunk data from request body
        val chunkData = try {
            request.inputStream.readBytes()
        } catch (e: IOException) {
            logger.error("Failed to read request body for upload $id", e)
            throw RuntimeException("Failed to read upload chunk data", e)
        }

        if (chunkData.isEmpty()) {
            throw IllegalArgumentException("Request body is empty")
        }

        logger.debug("Received chunk: size=${chunkData.size} bytes, offset=$offset")

        // Append chunk (service handles MinIO upload and database update)
        val newOffset = uploadService.appendChunk(uploadId, offset, chunkData)

        logger.info("Chunk uploaded successfully: id=$id, newOffset=$newOffset")

        return ResponseEntity
            .noContent()
            .header("Upload-Offset", newOffset.toString())
            .header("Tus-Resumable", tusVersion)
            .build()
    }

    /**
     * DELETE /uploads/{id}
     * Terminates an upload and deletes associated resources (termination extension)
     */
    @DeleteMapping("/{id}")
    fun deleteUpload(
        @PathVariable id: String,
        @RequestHeader(value = "Tus-Resumable", required = false) tusResumable: String?
    ): ResponseEntity<Void> {
        logger.info("DELETE request received for upload: $id")

        // Validate Tus-Resumable header
        validateTusVersion(tusResumable)

        // Parse UUID from path
        val uploadId = try {
            UUID.fromString(id)
        } catch (e: IllegalArgumentException) {
            throw UploadNotFoundException("Invalid upload ID format: $id")
        }

        // Delete upload (deletes from MinIO and database)
        uploadService.deleteUpload(uploadId)

        logger.info("Upload deleted successfully: $id")

        return ResponseEntity
            .noContent()
            .header("Tus-Resumable", tusVersion)
            .build()
    }

    /**
     * GET /uploads/{id}/file
     * Download the uploaded file (non-TUS endpoint, for convenience)
     * Note: This endpoint is kept for compatibility but should be moved to FileController in Step 6
     */
    @GetMapping("/{id}/file")
    fun downloadFile(@PathVariable id: String): ResponseEntity<InputStreamResource> {
        logger.info("Download request received for upload: $id")

        // Parse UUID from path
        val uploadId = try {
            UUID.fromString(id)
        } catch (e: IllegalArgumentException) {
            throw UploadNotFoundException("Invalid upload ID format: $id")
        }

        val upload = uploadService.getUploadOrThrow(uploadId)
        
        if (upload.status != com.model.UploadStatus.COMPLETED) {
            throw IllegalStateException("Upload is not yet complete")
        }

        if (upload.objectKey == null) {
            throw IllegalStateException("Upload does not have a final object key")
        }

        // Get file stream from MinIO
        val inputStream = storageService.getObject(upload.bucket, upload.objectKey!!)
        val filename = upload.filename

        return ResponseEntity
            .ok()
            .header("Content-Type", upload.contentType ?: "application/octet-stream")
            .header("Content-Disposition", "attachment; filename=\"$filename\"")
            .body(InputStreamResource(inputStream))
    }

    /**
     * Validates the Tus-Resumable header
     */
    private fun validateTusVersion(tusResumable: String?) {
        if (tusResumable.isNullOrBlank()) {
            throw MissingHeaderException("Tus-Resumable")
        }

        if (tusResumable != REQUIRED_TUS_VERSION) {
            throw UnsupportedVersionException(
                "Unsupported TUS version: $tusResumable. Supported version: $REQUIRED_TUS_VERSION"
            )
        }
    }

    /**
     * Builds the Location URL for a newly created upload
     */
    private fun buildLocationUrl(request: HttpServletRequest, uploadId: String): String {
        val scheme = request.scheme
        val serverName = request.serverName
        val serverPort = request.serverPort
        val contextPath = request.contextPath

        val portPart = when {
            (scheme == "http" && serverPort == 80) || (scheme == "https" && serverPort == 443) -> ""
            else -> ":$serverPort"
        }

        return "$scheme://$serverName$portPart$contextPath/uploads/$uploadId"
    }
}

