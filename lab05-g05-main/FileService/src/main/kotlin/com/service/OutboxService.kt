package com.service

import com.entity.OutboxEvent
import com.repository.OutboxEventRepository
import com.fasterxml.jackson.databind.ObjectMapper
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Service for managing outbox events
 * Implements Transactional Outbox Pattern for reliable event publishing
 */
@Service
class OutboxService(
    private val outboxEventRepository: OutboxEventRepository,
    private val objectMapper: ObjectMapper
) {
    
    private val logger = LoggerFactory.getLogger(OutboxService::class.java)

    /**
     * Saves an event to the outbox table within the same transaction
     * as the business operation
     */
    @Transactional
    fun saveEvent(
        aggregateId: UUID,
        aggregateType: String,
        eventType: String,
        payload: Any
    ): OutboxEvent {
        logger.debug("Saving outbox event: type=$eventType, aggregateId=$aggregateId")
        
        val payloadJson = objectMapper.writeValueAsString(payload)
        
        val event = OutboxEvent(
            aggregateId = aggregateId,
            aggregateType = aggregateType,
            eventType = eventType,
            payload = payloadJson
        )
        
        return outboxEventRepository.save(event)
    }

    /**
     * Finds all unpublished events (for polling-based relay as fallback)
     */
    @Transactional(readOnly = true)
    fun findUnpublishedEvents(): List<OutboxEvent> {
        return outboxEventRepository.findUnpublishedEvents()
    }

    /**
     * Marks an event as published
     */
    @Transactional
    fun markAsPublished(eventId: UUID) {
        val event = outboxEventRepository.findById(eventId).orElse(null)
        if (event != null) {
            event.publishedAt = java.time.Instant.now()
            outboxEventRepository.save(event)
        }
    }
}
