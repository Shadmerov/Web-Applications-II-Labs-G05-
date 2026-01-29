package com.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing a logical file in the system
 * A File persists across versions and sharing relations
 */
@Entity
@Table(name = "files", indexes = [
    Index(name = "idx_file_owner", columnList = "owner_id"),
    Index(name = "idx_file_created_at", columnList = "created_at")
])
data class File(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "owner_id", nullable = false)
    var ownerId: UUID,
    
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "current_version_id", nullable = true)
    var currentVersion: FileVersion? = null,
    
    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: Instant = Instant.now(),
    
    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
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
}

