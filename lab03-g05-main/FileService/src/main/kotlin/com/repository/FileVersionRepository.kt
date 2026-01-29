package com.repository

import com.entity.File
import com.entity.FileVersion
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

/**
 * Repository for FileVersion entities
 */
@Repository
interface FileVersionRepository : JpaRepository<FileVersion, UUID> {
    /**
     * Find all versions of a file, ordered by version number descending
     */
    fun findByFileOrderByVersionNumberDesc(file: File, pageable: Pageable): Page<FileVersion>
    
    /**
     * Find a specific version of a file
     */
    fun findByFileAndVersionNumber(file: File, versionNumber: Int): FileVersion?
    
    /**
     * Get the maximum version number for a file
     */
    @Query("SELECT COALESCE(MAX(fv.versionNumber), 0) FROM FileVersion fv WHERE fv.file = :file")
    fun getMaxVersionNumber(@Param("file") file: File): Int
    
    /**
     * Count versions for a file
     */
    fun countByFile(file: File): Long
}

