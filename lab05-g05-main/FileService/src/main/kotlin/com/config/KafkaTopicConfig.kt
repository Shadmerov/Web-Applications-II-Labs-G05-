package com.config

import org.apache.kafka.clients.admin.NewTopic
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder

/**
 * Kafka topic configuration for FileService
 */
@Configuration
class KafkaTopicConfig {

    companion object {
        const val FILE_UPLOAD_COMPLETED_TOPIC = "file-upload.completed"
    }

    @Bean
    fun fileUploadCompletedTopic(): NewTopic {
        return TopicBuilder.name(FILE_UPLOAD_COMPLETED_TOPIC)
            .partitions(3)
            .replicas(1)
            .build()
    }
}
