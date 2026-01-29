package com.service

import com.config.KafkaTopicConfig
import com.dto.FileUploadCompletedEvent
import org.slf4j.LoggerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.support.SendResult
import org.springframework.stereotype.Service
import java.util.UUID
import java.util.concurrent.CompletableFuture

/**
 * Service responsible for publishing file upload events to Kafka
 */
@Service
class KafkaEventPublisher(
    private val kafkaTemplate: KafkaTemplate<String, FileUploadCompletedEvent>
) {
    
    private val logger = LoggerFactory.getLogger(KafkaEventPublisher::class.java)

    /**
     * Publishes a file upload completed event to Kafka
     * 
     * @param event The file upload completed event
     * @return CompletableFuture with the send result
     */
    fun publishFileUploadCompleted(event: FileUploadCompletedEvent): CompletableFuture<SendResult<String, FileUploadCompletedEvent>> {
        logger.info("Publishing file upload completed event: fileId=${event.fileId}, filename=${event.filename}")
        
        val future = kafkaTemplate.send(
            KafkaTopicConfig.FILE_UPLOAD_COMPLETED_TOPIC,
            event.fileId.toString(),
            event
        )

        future.whenComplete { result, ex ->
            if (ex != null) {
                logger.error("Failed to publish file upload event for fileId=${event.fileId}: ${ex.message}", ex)
            } else {
                logger.info("Successfully published file upload event: fileId=${event.fileId}, offset=${result.recordMetadata.offset()}")
            }
        }

        return future
    }

    /**
     * Publishes a file upload completed event synchronously (for critical paths)
     */
    fun publishFileUploadCompletedSync(event: FileUploadCompletedEvent) {
        try {
            val result = kafkaTemplate.send(
                KafkaTopicConfig.FILE_UPLOAD_COMPLETED_TOPIC,
                event.fileId.toString(),
                event
            ).get()
            
            logger.info("Successfully published file upload event synchronously: fileId=${event.fileId}, offset=${result.recordMetadata.offset()}")
        } catch (ex: Exception) {
            logger.error("Failed to publish file upload event synchronously for fileId=${event.fileId}: ${ex.message}", ex)
            throw RuntimeException("Failed to publish Kafka event", ex)
        }
    }
}
