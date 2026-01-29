package com.service

import com.entity.File
import com.entity.Upload
import com.exception.FileNotFoundException
import com.repository.FileRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Service layer for file management operations
 */
@Service
class FileService(
    val fileRepository: FileRepository
) {
    private val logger = LoggerFactory.getLogger(FileService::class.java)

    /**
     * Create a new File from a completed upload
     */
    @Transactional
    fun createFileFromUpload(upload: Upload, ownerId: UUID, storageService: com.storage.StorageService): File {
        logger.info("Creating file from upload: uploadId={}, ownerId={}", upload.id, ownerId)
        
        if (upload.objectKey == null) {
            throw IllegalStateException("Upload must have an object key before creating file")
        }
        
        // Create File entity
        val file = File(
            id = null,
            ownerId = ownerId,
            department = upload.department
        )
        val savedFile = fileRepository.save(file)
        logger.debug("Created File entity: fileId={}", savedFile.id)
        
        return savedFile
    }

    /**
     * Get file by ID
     */
    @Transactional(readOnly = true)
    fun getFileById(fileId: UUID): File {
        return fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }
    }

    /**
     * Delete a file
     */
    @Transactional
    fun deleteFile(fileId: UUID) {
        logger.info("Deleting file: fileId={}", fileId)
        
        val file = fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }
        
        // Delete file
        fileRepository.delete(file)
        
        logger.info("Deleted file: fileId={}", fileId)
    }
}

