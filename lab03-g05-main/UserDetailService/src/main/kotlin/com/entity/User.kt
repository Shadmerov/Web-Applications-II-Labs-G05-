package com.entity

import com.model.UserRole
import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity representing a user in the system
 * Stores business user information distinct from authentication credentials
 */
@Entity
@Table(name = "users", indexes = [
    Index(name = "idx_user_email", columnList = "email"),
    Index(name = "idx_user_organization", columnList = "organization")
])
data class User(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "full_name", nullable = false)
    var fullName: String,
    
    @Column(nullable = false, unique = true)
    var email: String,
    
    @Column(nullable = false)
    var organization: String,
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var role: UserRole = UserRole.VIEWER,
    
    @Column
    var department: String? = null,
    
    @Column(name = "storage_quota")
    var storageQuota: Long? = null, // in bytes
    
    @Column(columnDefinition = "TEXT")
    var notes: String? = null,
    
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

