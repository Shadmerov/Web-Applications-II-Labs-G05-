package com.repository

import com.entity.File
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Repository for File entities
 */
@Repository
interface FileRepository : JpaRepository<File, UUID> {
    /**
     * Find files by owner
     */
    fun findByOwnerId(ownerId: UUID, pageable: Pageable): Page<File>
    
    /**
     * Count files by owner
     */
    fun countByOwnerId(ownerId: UUID): Long

    /**
     * Find files by department
     */
    fun findByDepartment(department: String, pageable: Pageable): Page<File>
}

