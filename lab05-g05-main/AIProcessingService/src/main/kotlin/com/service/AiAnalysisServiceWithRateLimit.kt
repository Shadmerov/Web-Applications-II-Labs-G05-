package com.service

import com.dto.AiMetadata
import com.dto.FileUploadCompletedEvent
import com.entity.FileMetadata
import com.repository.FileMetadataRepository
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.time.Instant

/**
 * Service for AI-powered document analysis with rate limiting
 * Generates summaries, tags, and sensitivity classifications
 */
@Service
class AiAnalysisService(
    private val chatClient: ChatClient,
    private val fileServiceClient: FileServiceClient,
    private val fileMetadataRepository: FileMetadataRepository,
    private val rateLimitService: RateLimitService,
    @Value("\${ai.rag.enabled:false}") private val ragEnabled: Boolean
) {
    // RagService is optional - only injected when ai.rag.enabled=true
    @Autowired(required = false)
    private var ragService: RagService? = null
    
    private val logger = LoggerFactory.getLogger(AiAnalysisService::class.java)

    /**
     * Processes a file upload event by:
     * 1. Checking rate limits
     * 2. Downloading the file content
     * 3. Analyzing it with AI
     * 4. Sending metadata back to FileService
     */
    fun processFile(event: FileUploadCompletedEvent) {
        logger.info("Processing file with AI: fileId=${event.fileId}, filename=${event.filename}")
        
        // Check if already processed
        if (fileMetadataRepository.existsByFileVersionId(event.fileVersionId)) {
            logger.info("File already processed: fileVersionId=${event.fileVersionId}")
            return
        }
        
        // Create pending metadata entry
        val metadata = FileMetadata(
            fileVersionId = event.fileVersionId,
            fileId = event.fileId,
            summary = null,
            tags = emptyList(),
            sensitivity = null,
            processingStatus = "PROCESSING"
        )
        fileMetadataRepository.save(metadata)
        
        try {
            // 1. Download file content
            val fileContent = fileServiceClient.downloadFileContent(event.fileVersionId)
            
            val textContent = if (event.contentType.lowercase().contains("pdf")) {
                try {
                    org.apache.pdfbox.pdmodel.PDDocument.load(fileContent).use { document ->
                        org.apache.pdfbox.text.PDFTextStripper().getText(document)
                    }
                } catch (e: Exception) {
                    logger.error("Failed to parse PDF content", e)
                    "Error parsing PDF content: ${e.message}"
                }
            } else {
                String(fileContent, Charsets.UTF_8)
            }
            
            // 2. Truncate if too long (to save tokens)
            val truncatedContent = if (textContent.length > 10000) {
                textContent.substring(0, 10000) + "\n\n[Content truncated...]"
            } else {
                textContent
            }
            
            // 3. Generate AI metadata with rate limiting
            val aiMetadata = generateMetadataWithRateLimit(truncatedContent, event.ownerUserId.toString())

            // 4. Store in RAG vector database (if enabled and service available)
            if (ragEnabled && ragService != null) {
                try {
                    ragService?.processDocument(
                        fileVersionId = event.fileVersionId,
                        fileId = event.fileId,
                        ownerUserId = event.ownerUserId,
                        content = textContent,
                        sensitivity = aiMetadata.sensitivity,
                        fileName = event.filename
                    )
                    logger.info("Document indexed in vector store: fileVersionId=${event.fileVersionId}")
                } catch (e: Exception) {
                    logger.error("Failed to index document in vector store", e)
                    // Continue - don't fail the whole process
                }
            } else if (ragEnabled && ragService == null) {
                logger.warn("RAG is enabled but RagService is not available (check embedding configuration)")
            }
            
            // 5. Update metadata in database
            val updatedMetadata = metadata.copy(
                summary = aiMetadata.summary,
                tags = aiMetadata.tags,
                sensitivity = aiMetadata.sensitivity,
                processingStatus = "COMPLETED",
                updatedAt = Instant.now()
            )
            fileMetadataRepository.save(updatedMetadata)
            
            // 6. Send metadata back to FileService
            val metadataMap = mapOf(
                "summary" to aiMetadata.summary,
                "tags" to aiMetadata.tags,
                "sensitivity" to aiMetadata.sensitivity,
                "processingStatus" to "COMPLETED"
            )
            fileServiceClient.sendAiMetadata(event.fileVersionId, metadataMap)
            
            logger.info("Successfully generated AI metadata for file: fileId=${event.fileId}")
            
        } catch (e: Exception) {
            logger.error("Error processing file: fileId=${event.fileId}, error=${e.message}", e)
            
            // Update metadata with failure status
            val failedMetadata = metadata.copy(
                processingStatus = "FAILED",
                errorMessage = e.message,
                updatedAt = Instant.now()
            )
            fileMetadataRepository.save(failedMetadata)
            
            // Send failure status to FileService
            try {
                val failureMetadata = mapOf(
                    "processingStatus" to "FAILED",
                    "errorMessage" to (e.message ?: "Unknown error")
                )
                fileServiceClient.sendAiMetadata(event.fileVersionId, failureMetadata)
            } catch (sendError: Exception) {
                logger.error("Failed to send failure status: ${sendError.message}")
            }
            
            throw e
        }
    }

    /**
     * Generates AI metadata with rate limiting
     * Waits for rate limit permit before making LLM call
     */
    private fun generateMetadataWithRateLimit(documentContent: String, userId: String): AiMetadata {
        // Check rate limit (wait up to 30 seconds for permit)
        val permitted = rateLimitService.waitForPermit(userId, timeoutSeconds = 30)
        
        if (!permitted) {
            logger.error("Rate limit timeout for user: $userId")
            throw RateLimitException("AI service rate limit exceeded. Please try again later.")
        }

        logger.info("Rate limit check passed for user: $userId")
        return generateMetadata(documentContent)
    }

    /**
     * Generates AI metadata (summary, tags, sensitivity) for document content
     */
    private fun generateMetadata(documentContent: String): AiMetadata {
        val prompt = buildPrompt(documentContent)
        
        logger.debug("Sending prompt to LLM (length: ${prompt.length} chars)")
        
        try {
            val metadata = chatClient.prompt()
                .user(prompt)
                .call()
                .entity(AiMetadata::class.java)
            
            if (metadata == null) {
                logger.warn("LLM returned null metadata")
                return AiMetadata(
                    summary = "Unable to generate summary",
                    tags = listOf("unprocessed"),
                    sensitivity = "UNKNOWN"
                )
            }

            logger.info("LLM generated metadata: tags=${metadata.tags.size}, sensitivity=${metadata.sensitivity}")
            return metadata
            
        } catch (e: Exception) {
            logger.error("LLM call failed: ${e.message}", e)
            
            // Return fallback metadata
            return AiMetadata(
                summary = "AI processing failed: ${e.message}",
                tags = listOf("unprocessed", "error"),
                sensitivity = "INTERNAL"
            )
        }
    }

    /**
     * Builds the prompt for the LLM
     */
    private fun buildPrompt(documentContent: String): String {
        return """
You are a document analysis assistant. Read the text provided below and return a JSON object with these exact fields:

- "summary": A concise 3-6 sentence summary of the document
- "tags": An array of 5-10 short keywords that describe the document's content
- "sensitivity": Choose ONE of: "PUBLIC", "INTERNAL", "CONFIDENTIAL", "HIGHLY_CONFIDENTIAL"

Sensitivity Guidelines:
- PUBLIC: Information suitable for public disclosure
- INTERNAL: Information for internal use only
- CONFIDENTIAL: Sensitive business information
- HIGHLY_CONFIDENTIAL: Critical sensitive information (financial data, PII, trade secrets)

Return ONLY a valid JSON object, no additional text or formatting.

Document Text:
$documentContent

JSON Response:
""".trimIndent()
    }
}

/**
 * Exception thrown when rate limit is exceeded
 */
class RateLimitException(message: String) : RuntimeException(message)
