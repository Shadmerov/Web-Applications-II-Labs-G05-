package com.repository

import com.entity.File
import com.entity.FileShare
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Repository for FileShare entities
 */
@Repository
interface FileShareRepository : JpaRepository<FileShare, UUID> {
    /**
     * Find all shares for a file
     */
    fun findByFile(file: File, pageable: Pageable): Page<FileShare>
    
    /**
     * Find all files shared with a user
     */
    fun findBySharedWithUserId(userId: UUID, pageable: Pageable): Page<FileShare>
    
    /**
     * Find a specific share by file and user
     */
    fun findByFileAndSharedWithUserId(file: File, userId: UUID): FileShare?
    
    /**
     * Find a specific share by file ID and user ID
     */
    fun findByFileIdAndSharedWithUserId(fileId: UUID, userId: UUID): FileShare?
    
    /**
     * Check if a file is shared with a user
     */
    fun existsByFileAndSharedWithUserId(file: File, userId: UUID): Boolean
    
    /**
     * Delete all shares for a file
     */
    fun deleteByFile(file: File)
}

