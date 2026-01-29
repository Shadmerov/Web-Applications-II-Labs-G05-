package com.repository

import com.entity.DocumentEmbedding
import com.entity.FileMetadata
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Repository for DocumentEmbedding entities
 */
@Repository
interface DocumentEmbeddingRepository : JpaRepository<DocumentEmbedding, UUID> {
    
    fun findByFileId(fileId: UUID): List<DocumentEmbedding>
    
    fun findByFileVersionId(fileVersionId: UUID): List<DocumentEmbedding>
    
    fun findByOwnerUserId(ownerUserId: UUID): List<DocumentEmbedding>
    
    fun deleteByFileVersionId(fileVersionId: UUID)
}

/**
 * Repository for FileMetadata entities
 */
@Repository
interface FileMetadataRepository : JpaRepository<FileMetadata, UUID> {
    
    fun findByFileVersionId(fileVersionId: UUID): FileMetadata?
    
    fun findByFileId(fileId: UUID): List<FileMetadata>
    
    fun existsByFileVersionId(fileVersionId: UUID): Boolean
}
