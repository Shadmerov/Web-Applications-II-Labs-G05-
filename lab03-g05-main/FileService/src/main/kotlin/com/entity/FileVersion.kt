package com.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing an immutable snapshot of a file at a given revision
 * Each FileVersion stores metadata for a specific version of a file
 */
@Entity
@Table(name = "file_versions", indexes = [
    Index(name = "idx_file_version_file", columnList = "file_id"),
    Index(name = "idx_file_version_version", columnList = "file_id,version_number")
])
data class FileVersion(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    var file: File,
    
    @Column(name = "version_number", nullable = false)
    var versionNumber: Int,
    
    @Column(nullable = false)
    var filename: String,
    
    @Column(name = "content_type")
    var contentType: String? = null,
    
    @Column(nullable = false)
    var size: Long,
    
    @Column
    var checksum: String? = null,
    
    @Column(name = "object_key", nullable = false)
    var objectKey: String,
    
    @Column(name = "bucket", nullable = false)
    var bucket: String,
    
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    var uploadedAt: Instant = Instant.now()
) {
    /**
     * Sets the timestamp before persisting a new entity
     */
    @PrePersist
    fun prePersist() {
        uploadedAt = Instant.now()
    }
}

