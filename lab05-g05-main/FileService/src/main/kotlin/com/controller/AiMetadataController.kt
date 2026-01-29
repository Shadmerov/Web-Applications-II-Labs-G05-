package com.controller

import com.dto.AiMetadataResponseDTO
import com.service.AiMetadataService
import org.slf4j.LoggerFactory
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.*
import java.util.UUID

/**
 * Controller for AI metadata operations
 */
@RestController
@RequestMapping("/api/v1/files")
class AiMetadataController(
    private val aiMetadataService: AiMetadataService
) {
    
    private val logger = LoggerFactory.getLogger(AiMetadataController::class.java)

    /**
     * Receives AI-generated metadata for a file version
     * Only accessible by authenticated service accounts (OAuth2 client credentials)
     */
    @PostMapping("/{fileVersionId}/ai-metadata")
    fun receiveAiMetadata(
        @PathVariable fileVersionId: UUID,
        @RequestBody request: AiMetadataRequest
    ): ResponseEntity<AiMetadataResponseDTO> {
        logger.info("Received AI metadata for file: fileVersionId=$fileVersionId, status=${request.processingStatus}")
        
        val metadata = aiMetadataService.saveAiMetadata(fileVersionId, request)
        
        return ResponseEntity.ok(metadata)
    }

    /**
     * Retrieves AI metadata for a file version
     */
    @GetMapping("/{fileVersionId}/ai-metadata")
    fun getAiMetadata(
        @PathVariable fileVersionId: UUID
    ): ResponseEntity<AiMetadataResponseDTO> {
        logger.info("Retrieving AI metadata for file: fileVersionId=$fileVersionId")
        
        val metadata = aiMetadataService.getAiMetadata(fileVersionId)
        
        return if (metadata != null) {
            ResponseEntity.ok(metadata)
        } else {
            ResponseEntity.notFound().build()
        }
    }
    
    /**
     * Retrieves all AI metadata for a file (across all versions)
     */
    @GetMapping("/file/{fileId}/ai-metadata")
    fun getAllAiMetadataForFile(
        @PathVariable fileId: UUID
    ): ResponseEntity<List<AiMetadataResponseDTO>> {
        logger.info("Retrieving all AI metadata for file: fileId=$fileId")
        
        val metadataList = aiMetadataService.getAllAiMetadataForFile(fileId)
        
        return ResponseEntity.ok(metadataList)
    }
}

/**
 * DTO for AI metadata requests
 */
data class AiMetadataRequest(
    val summary: String? = null,
    val tags: List<String>? = null,
    val sensitivity: String? = null,
    val processingStatus: String = "COMPLETED",
    val errorMessage: String? = null
)
