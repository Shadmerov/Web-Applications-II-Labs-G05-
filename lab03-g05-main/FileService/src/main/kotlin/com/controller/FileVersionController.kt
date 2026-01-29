package com.controller

import com.entity.File
import com.exception.FileNotFoundException
import com.model.UploadInfo
import com.repository.FileRepository
import com.service.FileService
import com.service.UploadService
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * REST Controller for file version management
 */
@RestController
@RequestMapping("/api/v1/files")
@Tag(name = "File Versions", description = "File version management API")
class FileVersionController(
    private val fileService: FileService,
    private val uploadService: UploadService,
    private val fileRepository: com.repository.FileRepository,
    @Value("\${tus.supported-version:1.0.0}") private val tusVersion: String
) {
    private val logger = LoggerFactory.getLogger(FileVersionController::class.java)

    /**
     * POST /api/v1/files/{fileId}/versions
     * Creates a new TUS upload session for uploading a new version of an existing file
     */
    @PostMapping("/{fileId}/versions")
    @Operation(
        summary = "Create new version upload",
        description = "Creates a new TUS upload session for uploading a new version of an existing file"
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "201", description = "Upload session created successfully"),
            ApiResponse(responseCode = "404", description = "File not found")
        ]
    )
    fun createVersionUpload(
        @Parameter(description = "File UUID", required = true)
        @PathVariable fileId: UUID,
        
        @RequestHeader(value = "Tus-Resumable", required = false) tusResumable: String?,
        @RequestHeader(value = "Upload-Length", required = false) uploadLength: String?,
        @RequestHeader(value = "Upload-Metadata", required = false) uploadMetadata: String?,
        request: HttpServletRequest
    ): ResponseEntity<Void> {
        logger.info("POST request received - Creating new version upload for file: {}", fileId)

        // Validate file exists
        val file = fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }

        // Validate Tus-Resumable header
        if (tusResumable != tusVersion) {
            throw com.exception.UnsupportedVersionException(
                "Unsupported TUS version: $tusResumable. Supported version: $tusVersion"
            )
        }

        // Validate Upload-Length header
        if (uploadLength.isNullOrBlank()) {
            throw com.exception.MissingHeaderException("Upload-Length")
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

        // Create upload linked to the file
        val uploadId = try {
            uploadService.createUploadForFile(length, metadata, file)
        } catch (e: Exception) {
            logger.error("Failed to create version upload: fileId=$fileId, length=$length", e)
            throw e
        }

        // Build Location URL
        val locationUrl = buildLocationUrl(request, uploadId.toString())

        logger.info("Version upload created successfully: fileId={}, uploadId={}, length={}", fileId, uploadId, length)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .header("Location", locationUrl)
            .header("Tus-Resumable", tusVersion)
            .header("Upload-Offset", "0")
            .build()
    }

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

