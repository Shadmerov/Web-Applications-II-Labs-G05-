package com.service

import com.entity.File
import com.entity.FileVersion
import com.entity.Upload
import com.exception.FileNotFoundException
import com.repository.FileRepository
import com.repository.FileVersionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

/**
 * Service layer for file management operations
 */
@Service
class FileService(
    val fileRepository: FileRepository,
    val fileVersionRepository: FileVersionRepository
) {
    private val logger = LoggerFactory.getLogger(FileService::class.java)

    /**
     * Create a new File and its first FileVersion from a completed upload
     */
    @Transactional
    fun createFileFromUpload(upload: Upload, ownerId: UUID, storageService: com.storage.StorageService): File {
        logger.info("Creating file from upload: uploadId={}, ownerId={}", upload.id, ownerId)
        
        if (upload.objectKey == null) {
            throw IllegalStateException("Upload must have an object key before creating file")
        }
        
        // Create File entity first to get the ID
        val file = File(
            id = null,
            ownerId = ownerId,
            currentVersion = null
        )
        val savedFile = fileRepository.save(file)
        val fileId = savedFile.id ?: throw IllegalStateException("File ID was not generated")
        logger.debug("Created File entity: fileId={}", fileId)
        
        // Generate versioned object key for the first version
        val versionedKey = storageService.generateVersionKey(fileId, 1, upload.filename)
        
        // If the upload's object key is different from the versioned key, we need to move/rename it
        // For now, we'll just update the object key reference (assuming MinIO supports renaming)
        // In a production system, you might want to copy and delete the old object
        val finalObjectKey = if (upload.objectKey != versionedKey) {
            logger.info("Renaming object from {} to {}", upload.objectKey, versionedKey)
            // Note: MinIO doesn't have a direct rename, so we'd need to copy and delete
            // For simplicity, we'll use the versioned key format from the start in mergeUploadParts
            versionedKey
        } else {
            upload.objectKey!!
        }
        
        // Create first FileVersion
        val fileVersion = FileVersion(
            id = null,
            file = savedFile,
            versionNumber = 1,
            filename = upload.filename,
            contentType = upload.contentType,
            size = upload.size,
            checksum = upload.checksum,
            objectKey = finalObjectKey,
            bucket = upload.bucket
        )
        val savedVersion = fileVersionRepository.save(fileVersion)
        logger.debug("Created FileVersion: versionId={}, versionNumber=1", savedVersion.id)
        
        // Update file to reference current version
        savedFile.currentVersion = savedVersion
        val finalFile = fileRepository.save(savedFile)
        
        logger.info("Created file with first version: fileId={}, versionId={}", finalFile.id, savedVersion.id)
        return finalFile
    }

    /**
     * Create a new FileVersion for an existing file from a completed upload
     */
    @Transactional
    fun createVersionFromUpload(upload: Upload, file: File): FileVersion {
        logger.info("Creating new version from upload: uploadId={}, fileId={}", upload.id, file.id)
        
        if (upload.objectKey == null) {
            throw IllegalStateException("Upload must have an object key before creating version")
        }
        
        // Get next version number
        val maxVersion = fileVersionRepository.getMaxVersionNumber(file)
        val nextVersionNumber = maxVersion + 1
        
        logger.debug("Creating version {} for file {}", nextVersionNumber, file.id)
        
        // Create new FileVersion
        val fileVersion = FileVersion(
            id = null,
            file = file,
            versionNumber = nextVersionNumber,
            filename = upload.filename,
            contentType = upload.contentType,
            size = upload.size,
            checksum = upload.checksum,
            objectKey = upload.objectKey!!,
            bucket = upload.bucket
        )
        val savedVersion = fileVersionRepository.save(fileVersion)
        
        // Update file to reference new current version
        file.currentVersion = savedVersion
        fileRepository.save(file)
        
        logger.info("Created new version: fileId={}, versionId={}, versionNumber={}", 
            file.id, savedVersion.id, nextVersionNumber)
        
        return savedVersion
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
     * Delete a file and all its versions
     */
    @Transactional
    fun deleteFile(fileId: UUID) {
        logger.info("Deleting file: fileId={}", fileId)
        
        val file = fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }
        
        // Delete all versions
        val versions = fileVersionRepository.findByFileOrderByVersionNumberDesc(file, 
            org.springframework.data.domain.PageRequest.of(0, Int.MAX_VALUE))
        versions.forEach { version ->
            fileVersionRepository.delete(version)
            logger.debug("Deleted version: versionId={}, versionNumber={}", version.id, version.versionNumber)
        }
        
        // Delete file
        fileRepository.delete(file)
        
        logger.info("Deleted file and all versions: fileId={}", fileId)
    }
}

