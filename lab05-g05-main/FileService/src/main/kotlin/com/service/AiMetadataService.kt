package com.service

import com.controller.AiMetadataRequest
import com.dto.AiMetadataResponseDTO
import com.entity.FileAiMetadata
import com.repository.FileAiMetadataRepository
import com.repository.UploadRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Service for managing AI-generated metadata
 */
@Service
class AiMetadataService(
    private val aiMetadataRepository: FileAiMetadataRepository,
    private val uploadRepository: UploadRepository
) {
    
    private val logger = LoggerFactory.getLogger(AiMetadataService::class.java)

    /**
     * Saves AI metadata for a file version
     */
    @Transactional
    fun saveAiMetadata(fileVersionId: UUID, request: AiMetadataRequest): AiMetadataResponseDTO {
        logger.info("Saving AI metadata for fileVersionId=$fileVersionId")
        
        // Get fileId from upload record
        val upload = uploadRepository.findById(fileVersionId).orElse(null)
        val fileId = upload?.file?.id ?: throw IllegalArgumentException("Upload not found for fileVersionId=$fileVersionId")

        // Check if metadata already exists
        val existing = aiMetadataRepository.findByFileVersionId(fileVersionId)
        
        val metadata = if (existing != null) {
            // Update existing
            logger.info("Updating existing AI metadata for fileVersionId=$fileVersionId")
            existing.apply {
                if (request.summary != null) summary = request.summary
                if (request.tags != null) tags = request.tags
                if (request.sensitivity != null) sensitivity = request.sensitivity
                processingStatus = request.processingStatus
                if (request.errorMessage != null) errorMessage = request.errorMessage
            }
        } else {
            // Create new
            logger.info("Creating new AI metadata for fileVersionId=$fileVersionId")
            FileAiMetadata(
                fileVersionId = fileVersionId,
                fileId = fileId,
                summary = request.summary,
                tags = request.tags ?: emptyList(),
                sensitivity = request.sensitivity,
                processingStatus = request.processingStatus,
                errorMessage = request.errorMessage
            )
        }
        
        val saved = aiMetadataRepository.save(metadata)
        
        logger.info("Successfully saved AI metadata: id=${saved.id}, status=${saved.processingStatus}")
        
        return toDTO(saved)
    }

    /**
     * Retrieves AI metadata for a file version
     */
    fun getAiMetadata(fileVersionId: UUID): AiMetadataResponseDTO? {
        val metadata = aiMetadataRepository.findByFileVersionId(fileVersionId)
        return metadata?.let { toDTO(it) }
    }

    /**
     * Retrieves all AI metadata for a file
     */
    fun getAllAiMetadataForFile(fileId: UUID): List<AiMetadataResponseDTO> {
        return aiMetadataRepository.findByFileId(fileId).map { toDTO(it) }
    }

    /**
     * Converts entity to DTO
     */
    private fun toDTO(entity: FileAiMetadata): AiMetadataResponseDTO {
        return AiMetadataResponseDTO(
            id = entity.id!!,
            fileVersionId = entity.fileVersionId,
            fileId = entity.fileId,
            summary = entity.summary,
            tags = entity.tags,
            sensitivity = entity.sensitivity,
            processingStatus = entity.processingStatus,
            errorMessage = entity.errorMessage,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt
        )
    }
}
