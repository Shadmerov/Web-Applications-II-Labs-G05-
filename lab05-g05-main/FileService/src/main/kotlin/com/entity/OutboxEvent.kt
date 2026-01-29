package com.entity

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.Instant
import java.util.UUID

/**
 * Outbox Event entity for Transactional Outbox Pattern
 * Ensures reliable event publishing with ACID guarantees
 */
@Entity
@Table(name = "outbox_events")
data class OutboxEvent(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "aggregate_id", nullable = false)
    val aggregateId: UUID,
    
    @Column(name = "aggregate_type", nullable = false)
    val aggregateType: String,
    
    @Column(name = "event_type", nullable = false)
    val eventType: String,
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    val payload: String,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
    
    @Column(name = "processed_at")
    var processedAt: Instant? = null,
    
    @Column(name = "published_at")
    var publishedAt: Instant? = null
) {
    companion object {
        const val AGGREGATE_TYPE_FILE = "File"
        const val EVENT_TYPE_UPLOAD_COMPLETED = "FileUploadCompleted"
    }
}
