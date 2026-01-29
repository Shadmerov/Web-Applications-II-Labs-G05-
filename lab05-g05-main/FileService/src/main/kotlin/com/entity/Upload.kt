package com.entity

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.model.UploadStatus
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing an upload record in PostgreSQL
 * Stores metadata about file uploads including status, offsets, and storage location
 */
@Entity
@Table(name = "uploads")
data class Upload(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(nullable = false)
    var filename: String,
    
    @Column(name = "content_type")
    var contentType: String? = null,
    
    @Column(nullable = false)
    var size: Long,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: UploadStatus = UploadStatus.PENDING,
    
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),
    
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now(),
    
    @Column(name = "completed_at")
    var completedAt: Instant? = null,
    
    @Column(nullable = false)
    var bucket: String,
    
    @Column(name = "object_key")
    var objectKey: String? = null,
    
    @Column
    var department: String? = null,
    
    @Column(name = "total_offset", nullable = false)
    var totalOffset: Long = 0,
    
    @Column(name = "part_count", nullable = false)
    var partCount: Int = 0,
    
    @Column(name = "merge_mode")
    var mergeMode: String? = null,
    
    @Column(name = "checksum")
    var checksum: String? = null,
    
    @Column(name = "metadata", columnDefinition = "TEXT")
    @Convert(converter = JsonMapConverter::class)
    var metadata: Map<String, String>? = null,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id")
    var file: File? = null
) {
    /**
     * Sets the timestamp before persisting a new entity
     */
    @PrePersist
    fun prePersist() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }
    
    /**
     * Updates the timestamp before updating
     */
    @PreUpdate
    fun preUpdate() {
        updatedAt = Instant.now()
    }
    
    /**
     * Checks if the upload is complete
     */
    fun isComplete(): Boolean {
        return status == UploadStatus.COMPLETED && totalOffset >= size
    }
}

/**
 * Converter for storing Map<String, String> as JSON in the database
 */
@Converter
class JsonMapConverter : AttributeConverter<Map<String, String>?, String?> {
    private val objectMapper = ObjectMapper()
    private val typeReference = object : TypeReference<Map<String, String>>() {}
    
    override fun convertToDatabaseColumn(attribute: Map<String, String>?): String? {
        return if (attribute == null) {
            null
        } else {
            try {
                objectMapper.writeValueAsString(attribute)
            } catch (e: Exception) {
                null
            }
        }
    }
    
    override fun convertToEntityAttribute(dbData: String?): Map<String, String>? {
        return if (dbData == null || dbData.isBlank()) {
            null
        } else {
            try {
                objectMapper.readValue(dbData, typeReference)
            } catch (e: Exception) {
                null
            }
        }
    }
}

