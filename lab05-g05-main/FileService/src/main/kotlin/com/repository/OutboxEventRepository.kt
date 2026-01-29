package com.repository

import com.entity.OutboxEvent
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.UUID

/**
 * Repository for OutboxEvent entities
 */
@Repository
interface OutboxEventRepository : JpaRepository<OutboxEvent, UUID> {
    
    /**
     * Find unpublished events for polling-based relay (fallback)
     */
    @Query("SELECT e FROM OutboxEvent e WHERE e.publishedAt IS NULL ORDER BY e.createdAt ASC")
    fun findUnpublishedEvents(): List<OutboxEvent>
    
    /**
     * Find events older than specified time (for cleanup)
     */
    fun findByCreatedAtBefore(cutoff: Instant): List<OutboxEvent>
}
