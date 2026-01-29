package com.entity

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing AI-generated metadata for a file version
 */
@Entity
@Table(name = "file_ai_metadata", indexes = [
    Index(name = "idx_ai_metadata_file_version", columnList = "file_version_id"),
    Index(name = "idx_ai_metadata_status", columnList = "processing_status")
])
data class FileAiMetadata(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "file_version_id", nullable = false, unique = true)
    var fileVersionId: UUID,
    
    @Column(name = "file_id", nullable = false)
    var fileId: UUID,
    
    @Column(columnDefinition = "TEXT")
    var summary: String? = null,
    
    @Column(name = "tags", columnDefinition = "TEXT")
    @Convert(converter = StringListConverter::class)
    var tags: List<String> = emptyList(),
    
    @Column(length = 50)
    var sensitivity: String? = null,
    
    @Column(name = "processing_status", nullable = false, length = 50)
    var processingStatus: String = "PENDING",
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    var errorMessage: String? = null,
    
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),
    
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
) {
    @PrePersist
    fun prePersist() {
        val now = Instant.now()
        createdAt = now
        updatedAt = now
    }
    
    @PreUpdate
    fun preUpdate() {
        updatedAt = Instant.now()
    }
}

/**
 * JPA Converter for storing List<String> as JSON in database
 */
@Converter
class StringListConverter : AttributeConverter<List<String>, String> {
    private val objectMapper = ObjectMapper()
    
    override fun convertToDatabaseColumn(attribute: List<String>?): String {
        return if (attribute.isNullOrEmpty()) {
            "[]"
        } else {
            objectMapper.writeValueAsString(attribute)
        }
    }
    
    override fun convertToEntityAttribute(dbData: String?): List<String> {
        return if (dbData.isNullOrBlank() || dbData == "[]") {
            emptyList()
        } else {
            objectMapper.readValue(dbData, object : TypeReference<List<String>>() {})
        }
    }
}
