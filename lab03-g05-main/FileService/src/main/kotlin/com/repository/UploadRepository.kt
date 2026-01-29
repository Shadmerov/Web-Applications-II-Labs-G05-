package com.repository

import com.entity.Upload
import com.model.UploadStatus
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Spring Data JPA Repository for Upload entities
 * Provides CRUD operations and custom query methods
 */
@Repository
interface UploadRepository : JpaRepository<Upload, UUID> {
    
    /**
     * Find uploads by status
     */
    fun findByStatus(status: UploadStatus): List<Upload>
    
    /**
     * Find uploads by multiple statuses
     */
    fun findByStatusIn(statuses: List<UploadStatus>): List<Upload>
    
    /**
     * Find uploads by status with pagination
     * Note: This will include DELETED if status is DELETED, controller should filter it out
     */
    fun findByStatus(status: UploadStatus, pageable: Pageable): Page<Upload>
    
    /**
     * Find uploads by content type excluding deleted
     */
    @Query("SELECT u FROM Upload u WHERE u.contentType = :contentType AND u.status != 'DELETED'")
    fun findByContentTypeNotDeleted(@Param("contentType") contentType: String, pageable: Pageable): Page<Upload>
    
    /**
     * Find uploads by status and content type with pagination
     * Note: This will include DELETED if status is DELETED, controller should filter it out
     */
    fun findByStatusAndContentType(
        status: UploadStatus,
        contentType: String,
        pageable: Pageable
    ): Page<Upload>
    
    /**
     * Count uploads by status
     */
    fun countByStatus(status: UploadStatus): Long
    
    /**
     * Find uploads that are not deleted
     */
    @Query("SELECT u FROM Upload u WHERE u.status != 'DELETED'")
    fun findAllNotDeleted(pageable: Pageable): Page<Upload>

    /**
     * Find the most recent upload linked to a File entity (by File.id)
     */
    fun findFirstByFile_IdOrderByCreatedAtDesc(fileId: UUID): Upload?
    
}

