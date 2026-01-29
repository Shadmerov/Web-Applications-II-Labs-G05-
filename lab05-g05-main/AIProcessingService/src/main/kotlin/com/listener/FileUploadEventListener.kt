package com.listener

import com.dto.FileUploadCompletedEvent
import com.service.AiAnalysisService
import org.slf4j.LoggerFactory
import org.springframework.kafka.annotation.KafkaListener
import org.springframework.kafka.support.Acknowledgment
import org.springframework.stereotype.Component

/**
 * Kafka listener for file upload events
 * Processes files asynchronously when uploads complete
 */
@Component
class FileUploadEventListener(
    private val aiAnalysisService: AiAnalysisService
) {
    
    private val logger = LoggerFactory.getLogger(FileUploadEventListener::class.java)

    @KafkaListener(
        topics = ["file-upload.completed"],
        groupId = "ai-processing-service",
        containerFactory = "kafkaListenerContainerFactory"
    )
    fun handleFileUploadCompleted(
        event: FileUploadCompletedEvent,
        acknowledgment: Acknowledgment
    ) {
        logger.info("Received file upload event: fileId=${event.fileId}, filename=${event.filename}")
        
        try {
            // Process the file with AI
            aiAnalysisService.processFile(event)
            
            // Manually acknowledge after successful processing
            acknowledgment.acknowledge()
            logger.info("Successfully processed file: fileId=${event.fileId}")
            
        } catch (e: Exception) {
            logger.error("Failed to process file: fileId=${event.fileId}, error=${e.message}", e)
            // Don't acknowledge - message will be retried
            // In production, consider implementing:
            // - Dead letter queue after N retries
            // - Exponential backoff
            // - Alert mechanisms
        }
    }
}
