package com.entity

import jakarta.persistence.*
import java.time.Instant
import java.util.UUID

/**
 * JPA Entity for storing document chunks with embeddings in pgvector
 */
@Entity
@Table(
    name = "document_embeddings",
    indexes = [
        Index(name = "idx_file_id", columnList = "file_id"),
        Index(name = "idx_owner_id", columnList = "owner_user_id")
    ]
)
data class DocumentEmbedding(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "file_version_id", nullable = false)
    val fileVersionId: UUID = UUID.randomUUID(),
    
    @Column(name = "file_id", nullable = false)
    val fileId: UUID = UUID.randomUUID(),
    
    @Column(name = "owner_user_id", nullable = false)
    val ownerUserId: UUID = UUID.randomUUID(),
    
    @Column(name = "chunk_index", nullable = false)
    val chunkIndex: Int = 0,
    
    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    val content: String = "",
    
    @Column(name = "sensitivity")
    val sensitivity: String? = null,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now()
)

/**
 * Entity for storing AI-generated metadata
 */
@Entity
@Table(name = "file_metadata")
data class FileMetadata(
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    val id: UUID? = null,
    
    @Column(name = "file_version_id", nullable = false, unique = true)
    val fileVersionId: UUID = UUID.randomUUID(),
    
    @Column(name = "file_id", nullable = false)
    val fileId: UUID = UUID.randomUUID(),
    
    @Column(name = "summary", columnDefinition = "TEXT")
    val summary: String? = null,
    
    @ElementCollection
    @CollectionTable(name = "file_tags", joinColumns = [JoinColumn(name = "metadata_id")])
    @Column(name = "tag")
    val tags: List<String> = emptyList(),
    
    @Column(name = "sensitivity")
    val sensitivity: String? = null,
    
    @Column(name = "processing_status", nullable = false)
    val processingStatus: String = "PENDING",
    
    @Column(name = "error_message", columnDefinition = "TEXT")
    val errorMessage: String? = null,
    
    @Column(name = "created_at", nullable = false)
    val createdAt: Instant = Instant.now(),
    
    @Column(name = "updated_at", nullable = false)
    val updatedAt: Instant = Instant.now()
)
