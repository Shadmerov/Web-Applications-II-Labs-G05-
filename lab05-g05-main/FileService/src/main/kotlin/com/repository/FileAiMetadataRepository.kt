package com.repository

import com.entity.FileAiMetadata
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface FileAiMetadataRepository : JpaRepository<FileAiMetadata, UUID> {
    fun findByFileVersionId(fileVersionId: UUID): FileAiMetadata?
    fun findByFileId(fileId: UUID): List<FileAiMetadata>
    fun existsByFileVersionId(fileVersionId: UUID): Boolean
}
