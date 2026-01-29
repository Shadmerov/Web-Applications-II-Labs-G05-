package com.service

import com.exception.*
import com.model.UploadInfo
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.io.IOException
import java.nio.file.*
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Service handling TUS protocol upload operations
 * Manages upload metadata, file storage, and state persistence
 */
@Service
class UploadService(
    @Value("\${tus.upload.directory:uploads}") private val uploadDirectory: String,
    @Value("\${tus.max-upload-size:104857600}") private val maxUploadSize: Long
) {
    private val logger = LoggerFactory.getLogger(UploadService::class.java)
    
    // In-memory storage for upload metadata
    private val uploads = ConcurrentHashMap<String, UploadInfo>()
    
    // Locks for each upload to prevent concurrent modifications
    private val uploadLocks = ConcurrentHashMap<String, ReentrantLock>()
    
    private val uploadPath: Path = Paths.get(uploadDirectory)

    init {
        try {
            // Create upload directory if it doesn't exist
            Files.createDirectories(uploadPath)
            logger.info("Upload directory initialized at: ${uploadPath.toAbsolutePath()}")
        } catch (e: IOException) {
            logger.error("Failed to create upload directory", e)
            throw RuntimeException("Could not initialize upload directory", e)
        }
    }

    /**
     * Creates a new upload resource
     * @param uploadLength Total size of the file to be uploaded
     * @param metadata Optional metadata from Upload-Metadata header
     * @return Upload ID (UUID)
     */
    fun createUpload(uploadLength: Long, metadata: Map<String, String>?): String {
        // Validate upload size
        if (uploadLength > maxUploadSize) {
            throw UploadTooLargeException(
                "Upload size ($uploadLength bytes) exceeds maximum ($maxUploadSize bytes)"
            )
        }

        if (uploadLength < 0) {
            throw IllegalArgumentException("Upload length cannot be negative")
        }

        val uploadId = UUID.randomUUID().toString()
        val filePath = uploadPath.resolve(uploadId)

        try {
            // Create empty file for the upload
            Files.createFile(filePath)
            logger.debug("Created upload file: $filePath")
        } catch (e: IOException) {
            logger.error("Failed to create upload file for ID: $uploadId", e)
            throw RuntimeException("Failed to create upload file", e)
        }

        // Store upload metadata
        val uploadInfo = UploadInfo(
            id = uploadId,
            uploadLength = uploadLength,
            offset = 0,
            metadata = metadata
        )
        uploads[uploadId] = uploadInfo
        uploadLocks[uploadId] = ReentrantLock()

        logger.info("Created upload: id=$uploadId, length=$uploadLength, metadata=$metadata")
        return uploadId
    }

    /**
     * Retrieves upload information
     * @param uploadId Upload resource ID
     * @return UploadInfo or null if not found
     */
    fun getUpload(uploadId: String): UploadInfo? {
        val upload = uploads[uploadId]
        
        if (upload != null) {
            upload.lastAccessedAt = Instant.now()
        }
        
        return upload
    }

    /**
     * Retrieves upload information, throwing exception if not found
     */
    fun getUploadOrThrow(uploadId: String): UploadInfo {
        return getUpload(uploadId) ?: throw UploadNotFoundException("Upload with ID $uploadId not found")
    }

    /**
     * Appends a chunk of data to an upload
     * @param uploadId Upload resource ID
     * @param expectedOffset Expected current offset (for validation)
     * @param data Chunk data to append
     * @return New offset after append
     */
    fun appendChunk(uploadId: String, expectedOffset: Long, data: ByteArray): Long {
        val lock = uploadLocks[uploadId] ?: throw UploadNotFoundException("Upload with ID $uploadId not found")
        
        // Use lock to prevent concurrent modifications to the same upload
        lock.withLock {
            val upload = getUploadOrThrow(uploadId)

            // Check if upload is already complete
            if (upload.isComplete) {
                throw UploadCompleteException("Upload $uploadId is already complete")
            }

            // Verify offset matches
            if (upload.offset != expectedOffset) {
                throw OffsetMismatchException(upload.offset, expectedOffset)
            }

            // Verify chunk doesn't exceed declared length
            if (upload.offset + data.size > upload.uploadLength) {
                throw IllegalArgumentException(
                    "Chunk size would exceed declared upload length. " +
                    "Current: ${upload.offset}, Chunk: ${data.size}, Total: ${upload.uploadLength}"
                )
            }

            val filePath = uploadPath.resolve(uploadId)
            
            try {
                // Append data to file
                Files.write(filePath, data, StandardOpenOption.APPEND)
                logger.debug("Appended ${data.size} bytes to upload $uploadId")
            } catch (e: IOException) {
                logger.error("Failed to write chunk for upload $uploadId", e)
                throw RuntimeException("Failed to write upload chunk", e)
            }

            // Update offset
            val newOffset = upload.updateOffset(data.size)
            
            if (upload.isComplete) {
                logger.info("Upload $uploadId completed. Total size: $newOffset bytes")
            }

            return newOffset
        }
    }

    /**
     * Deletes an upload and its associated file
     * @param uploadId Upload resource ID
     */
    fun deleteUpload(uploadId: String) {
        val upload = getUploadOrThrow(uploadId)
        val lock = uploadLocks[uploadId]

        lock?.withLock {
            val filePath = uploadPath.resolve(uploadId)

            try {
                Files.deleteIfExists(filePath)
                logger.debug("Deleted upload file: $filePath")
            } catch (e: IOException) {
                logger.error("Failed to delete upload file for ID: $uploadId", e)
            }

            uploads.remove(uploadId)
            uploadLocks.remove(uploadId)
            
            logger.info("Deleted upload: $uploadId")
        }
    }

    /**
     * Cleans up expired uploads (older than specified duration)
     * @param expirationDuration Duration after which uploads are considered expired
     * @return Number of uploads cleaned up
     */
    fun cleanupExpiredUploads(expirationDuration: Duration = Duration.ofHours(24)): Int {
        val now = Instant.now()
        var cleanedCount = 0

        uploads.entries.removeIf { (uploadId, uploadInfo) ->
            val isExpired = Duration.between(uploadInfo.lastAccessedAt, now) > expirationDuration
            
            if (isExpired) {
                try {
                    val filePath = uploadPath.resolve(uploadId)
                    Files.deleteIfExists(filePath)
                    uploadLocks.remove(uploadId)
                    cleanedCount++
                    logger.info("Cleaned up expired upload: $uploadId")
                    true
                } catch (e: Exception) {
                    logger.error("Failed to cleanup expired upload: $uploadId", e)
                    false
                }
            } else {
                false
            }
        }

        if (cleanedCount > 0) {
            logger.info("Cleaned up $cleanedCount expired uploads")
        }

        return cleanedCount
    }

    /**
     * Returns the number of active uploads
     */
    fun getActiveUploadCount(): Int = uploads.size

    /**
     * Returns the path to an upload file
     */
    fun getUploadFilePath(uploadId: String): Path = uploadPath.resolve(uploadId)

    /**
     * Returns the maximum allowed upload size
     */
    fun getMaxUploadSize(): Long = maxUploadSize
}
