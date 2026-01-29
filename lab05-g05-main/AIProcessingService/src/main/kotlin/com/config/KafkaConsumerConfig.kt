package com.config

import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.common.TopicPartition
import org.apache.kafka.common.serialization.StringDeserializer
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.annotation.EnableKafka
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory
import org.springframework.kafka.core.*
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer
import org.springframework.kafka.listener.DefaultErrorHandler
import org.springframework.kafka.support.serializer.JsonDeserializer
import org.springframework.util.backoff.FixedBackOff
import com.dto.FileUploadCompletedEvent

/**
 * Kafka consumer configuration with Dead Letter Queue support
 * 
 * Features:
 * - Manual acknowledgment mode for reliable message processing
 * - Dead Letter Queue (DLQ) after 3 retry attempts
 * - Fixed backoff of 2 seconds between retries
 * - JSON deserialization with trusted packages
 */
@Configuration
@EnableKafka
class KafkaConsumerConfig(
    @Value("\${spring.kafka.bootstrap-servers}") private val bootstrapServers: String
) {

    /**
     * Consumer factory with manual acknowledgment and JSON deserialization
     */
    @Bean
    fun consumerFactory(): ConsumerFactory<String, FileUploadCompletedEvent> {
        val props = mapOf(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to bootstrapServers,
            ConsumerConfig.GROUP_ID_CONFIG to "ai-processing-service",
            ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG to StringDeserializer::class.java,
            ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG to JsonDeserializer::class.java,
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest",
            ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG to false, // Manual acknowledgment
            JsonDeserializer.TRUSTED_PACKAGES to "*",
            JsonDeserializer.VALUE_DEFAULT_TYPE to FileUploadCompletedEvent::class.java.name
        )
        return DefaultKafkaConsumerFactory(props)
    }

    /**
     * Kafka template for publishing to DLQ
     */
    @Bean
    fun kafkaTemplate(): KafkaTemplate<String, FileUploadCompletedEvent> {
        return KafkaTemplate(producerFactory())
    }

    /**
     * Producer factory for DLQ messages
     */
    @Bean
    fun producerFactory(): ProducerFactory<String, FileUploadCompletedEvent> {
        val props = mapOf(
            "bootstrap.servers" to bootstrapServers,
            "key.serializer" to "org.apache.kafka.common.serialization.StringSerializer",
            "value.serializer" to "org.springframework.kafka.support.serializer.JsonSerializer"
        )
        return DefaultKafkaProducerFactory(props)
    }

    /**
     * Error handler with Dead Letter Queue support
     * 
     * Retry policy:
     * - 3 retry attempts
     * - 2 second delay between retries
     * - After 3 failures, message is sent to DLQ topic: file-upload.completed-dlq
     */
    @Bean
    fun errorHandler(kafkaTemplate: KafkaTemplate<String, FileUploadCompletedEvent>): DefaultErrorHandler {
        // Dead Letter Publishing Recoverer
        val deadLetterPublishingRecoverer = DeadLetterPublishingRecoverer(kafkaTemplate) { record, ex ->
            // Route failed messages to DLQ topic
            TopicPartition("file-upload.completed-dlq", record.partition())
        }

        // Fixed backoff: 2 seconds between retries, max 3 attempts
        val fixedBackOff = FixedBackOff(2000L, 3L)

        return DefaultErrorHandler(deadLetterPublishingRecoverer, fixedBackOff)
    }

    /**
     * Kafka listener container factory with DLQ error handler
     */
    @Bean
    fun kafkaListenerContainerFactory(
        consumerFactory: ConsumerFactory<String, FileUploadCompletedEvent>,
        errorHandler: DefaultErrorHandler
    ): ConcurrentKafkaListenerContainerFactory<String, FileUploadCompletedEvent> {
        val factory = ConcurrentKafkaListenerContainerFactory<String, FileUploadCompletedEvent>()
        factory.consumerFactory = consumerFactory
        factory.setCommonErrorHandler(errorHandler)
        // Manual acknowledgment mode
        factory.containerProperties.ackMode = org.springframework.kafka.listener.ContainerProperties.AckMode.MANUAL
        return factory
    }
}
