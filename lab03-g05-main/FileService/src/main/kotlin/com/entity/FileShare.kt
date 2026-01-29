package com.entity

import com.model.SharePermission
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing a file share relationship
 * Associates a file with a user and their permission level
 */
@Entity
@Table(name = "file_shares", indexes = [
    Index(name = "idx_file_share_file", columnList = "file_id"),
    Index(name = "idx_file_share_user", columnList = "shared_with_user_id"),
    Index(name = "idx_file_share_unique", columnList = "file_id,shared_with_user_id", unique = true)
])
data class FileShare(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "file_id", nullable = false)
    var file: File,
    
    @Column(name = "shared_with_user_id", nullable = false)
    var sharedWithUserId: UUID,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var permission: SharePermission = SharePermission.READ,
    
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

