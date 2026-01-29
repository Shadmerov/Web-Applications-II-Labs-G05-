package com.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.bodyToMono
import reactor.core.publisher.Mono
import java.util.UUID

/**
 * Client for communicating with FileService
 */
@Service
class FileServiceClient(
    private val fileServiceWebClient: WebClient
) {
    
    private val logger = LoggerFactory.getLogger(FileServiceClient::class.java)

    /**
     * Downloads file content from FileService
     */
    fun downloadFileContent(fileVersionId: UUID): ByteArray {
        logger.info("Downloading file content: fileVersionId=$fileVersionId")
        
        return fileServiceWebClient
            .get()
            .uri("/api/v1/files/$fileVersionId/content")
            .retrieve()
            .bodyToMono<ByteArray>()
            .block() ?: throw RuntimeException("Failed to download file content")
    }

    /**
     * Sends AI metadata back to FileService
     */
    fun sendAiMetadata(fileVersionId: UUID, metadata: Map<String, Any>) {
        logger.info("Sending AI metadata: fileVersionId=$fileVersionId")
        
        fileServiceWebClient
            .post()
            .uri("/api/v1/files/$fileVersionId/ai-metadata")
            .bodyValue(metadata)
            .retrieve()
            .bodyToMono<Void>()
            .doOnError { error ->
                logger.error("Failed to send AI metadata: fileVersionId=$fileVersionId, error=${error.message}")
            }
            .onErrorResume { Mono.empty() }
            .block()
    }
}
