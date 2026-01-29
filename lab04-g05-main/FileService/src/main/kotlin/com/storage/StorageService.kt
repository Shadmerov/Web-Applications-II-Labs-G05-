package com.storage

import io.minio.*
import io.minio.errors.MinioException
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import java.io.InputStream
import java.security.MessageDigest
import java.time.LocalDate
import java.util.UUID

/**
 * Service for managing object storage operations with MinIO
 * Handles bucket creation, object storage, retrieval, deletion, and composition
 */
@Service
class StorageService(
    @Value("\${minio.endpoint}") private val endpoint: String,
    @Value("\${minio.access-key}") private val accessKey: String,
    @Value("\${minio.secret-key}") private val secretKey: String,
    @Value("\${minio.bucket}") private val defaultBucket: String
) {
    private val logger = LoggerFactory.getLogger(StorageService::class.java)
    
    private val minioClient: MinioClient by lazy {
        MinioClient.builder()
            .endpoint(endpoint)
            .credentials(accessKey, secretKey)
            .build()
    }

    init {
        // Initialize bucket asynchronously or on first use
        // Don't fail bean creation if MinIO is temporarily unavailable
        try {
            initializeBucket()
        } catch (e: Exception) {
            logger.warn("Failed to initialize MinIO bucket during startup: {}. Will retry on first use.", defaultBucket, e)
        }
    }

    /**
     * Initializes the default bucket if it doesn't exist
     * This method is idempotent and can be called multiple times
     */
    fun initializeBucket() {
        try {
            val found = minioClient.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(defaultBucket)
                    .build()
            )
            
            if (!found) {
                minioClient.makeBucket(
                    MakeBucketArgs.builder()
                        .bucket(defaultBucket)
                        .build()
                )
                logger.info("Created MinIO bucket: $defaultBucket")
            } else {
                logger.debug("MinIO bucket already exists: $defaultBucket")
            }
        } catch (e: MinioException) {
            logger.error("Failed to initialize MinIO bucket: $defaultBucket", e)
            throw RuntimeException("Failed to initialize MinIO bucket: ${e.message}", e)
        } catch (e: Exception) {
            logger.error("Unexpected error initializing MinIO bucket", e)
            throw RuntimeException("Failed to initialize MinIO bucket: ${e.message}", e)
        }
    }
    
    /**
     * Ensures bucket exists, creating it if necessary
     * Called before operations that require the bucket
     */
    private fun ensureBucketExists() {
        try {
            if (!minioClient.bucketExists(
                BucketExistsArgs.builder()
                    .bucket(defaultBucket)
                    .build()
            )) {
                initializeBucket()
            }
        } catch (e: Exception) {
            logger.error("Failed to ensure bucket exists: $defaultBucket", e)
            throw RuntimeException("MinIO bucket not available: $defaultBucket", e)
        }
    }

    /**
     * Uploads an object to MinIO
     * @param bucket Bucket name (defaults to configured bucket)
     * @param objectKey Object key (path)
     * @param data Object data
     * @param contentType Content type of the object
     * @param size Size of the data in bytes
     */
    fun putObject(
        bucket: String = defaultBucket,
        objectKey: String,
        data: ByteArray,
        contentType: String? = "application/octet-stream",
        size: Long = data.size.toLong()
    ) {
        try {
            ensureBucketExists()
            val inputStream = data.inputStream()
            
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucket)
                    .`object`(objectKey)
                    .stream(inputStream, size, -1)
                    .contentType(contentType ?: "application/octet-stream")
                    .build()
            )
            
            logger.debug("Uploaded object to MinIO: $bucket/$objectKey (size: $size bytes)")
        } catch (e: MinioException) {
            logger.error("Failed to upload object to MinIO: $bucket/$objectKey", e)
            throw RuntimeException("Failed to upload object to MinIO: ${e.message}", e)
        } catch (e: Exception) {
            logger.error("Unexpected error uploading object to MinIO", e)
            throw RuntimeException("Failed to upload object to MinIO: ${e.message}", e)
        }
    }

    /**
     * Uploads an object from an InputStream to MinIO
     * @param bucket Bucket name
     * @param objectKey Object key
     * @param inputStream Input stream containing object data
     * @param size Size of the data in bytes
     * @param contentType Content type of the object
     */
    fun putObjectStream(
        bucket: String = defaultBucket,
        objectKey: String,
        inputStream: InputStream,
        size: Long,
        contentType: String? = "application/octet-stream"
    ) {
        try {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucket)
                    .`object`(objectKey)
                    .stream(inputStream, size, -1)
                    .contentType(contentType ?: "application/octet-stream")
                    .build()
            )
            
            logger.debug("Uploaded object stream to MinIO: $bucket/$objectKey (size: $size bytes)")
        } catch (e: MinioException) {
            logger.error("Failed to upload object stream to MinIO: $bucket/$objectKey", e)
            throw RuntimeException("Failed to upload object stream to MinIO", e)
        } catch (e: Exception) {
            logger.error("Unexpected error uploading object stream to MinIO", e)
            throw RuntimeException("Failed to upload object stream to MinIO", e)
        }
    }

    /**
     * Retrieves an object from MinIO
     * @param bucket Bucket name
     * @param objectKey Object key
     * @return InputStream containing the object data
     */
    fun getObject(bucket: String = defaultBucket, objectKey: String): InputStream {
        return try {
            minioClient.getObject(
                GetObjectArgs.builder()
                    .bucket(bucket)
                    .`object`(objectKey)
                    .build()
            )
        } catch (e: MinioException) {
            logger.error("Failed to get object from MinIO: $bucket/$objectKey", e)
            throw RuntimeException("Failed to get object from MinIO", e)
        } catch (e: Exception) {
            logger.error("Unexpected error getting object from MinIO", e)
            throw RuntimeException("Failed to get object from MinIO", e)
        }
    }

    /**
     * Deletes an object from MinIO
     * @param bucket Bucket name
     * @param objectKey Object key
     */
    fun deleteObject(bucket: String = defaultBucket, objectKey: String) {
        try {
            minioClient.removeObject(
                RemoveObjectArgs.builder()
                    .bucket(bucket)
                    .`object`(objectKey)
                    .build()
            )
            logger.debug("Deleted object from MinIO: $bucket/$objectKey")
        } catch (e: MinioException) {
            logger.error("Failed to delete object from MinIO: $bucket/$objectKey", e)
            throw RuntimeException("Failed to delete object from MinIO", e)
        } catch (e: Exception) {
            logger.error("Unexpected error deleting object from MinIO", e)
            throw RuntimeException("Failed to delete object from MinIO", e)
        }
    }

    /**
     * Checks if an object exists in MinIO
     * @param bucket Bucket name
     * @param objectKey Object key
     * @return true if object exists, false otherwise
     */
    fun objectExists(bucket: String = defaultBucket, objectKey: String): Boolean {
        return try {
            minioClient.statObject(
                StatObjectArgs.builder()
                    .bucket(bucket)
                    .`object`(objectKey)
                    .build()
            )
            true
        } catch (e: MinioException) {
            false
        } catch (e: Exception) {
            logger.error("Unexpected error checking object existence", e)
            false
        }
    }

    /**
     * Composes multiple objects into a single object
     * Since MinIO's composeObject API requires each part to be at least 5MB (except the last),
     * we use a different approach for small chunks:
     * 1. Download all parts
     * 2. Concatenate them in memory
     * 3. Upload the final object
     * 
     * @param bucket Bucket name
     * @param destinationKey Destination object key
     * @param sourceKeys List of source object keys to compose
     */
    fun composeObject(
        bucket: String = defaultBucket,
        destinationKey: String,
        sourceKeys: List<String>
    ) {
        try {
            ensureBucketExists()
            
            if (sourceKeys.isEmpty()) {
                throw IllegalArgumentException("Source keys list cannot be empty")
            }

            // Verify all source objects exist before composing
            sourceKeys.forEach { key ->
                if (!objectExists(bucket, key)) {
                    throw IllegalStateException("Source object does not exist: $bucket/$key")
                }
                logger.debug("Verified source object exists: $bucket/$key")
            }

            logger.info("Merging ${sourceKeys.size} parts into: $bucket/$destinationKey")
            
            // Download all parts and concatenate them
            val parts = sourceKeys.mapIndexed { index, key ->
                logger.debug("Downloading part $index: $key")
                val inputStream = getObject(bucket, key)
                val bytes = inputStream.readBytes()
                inputStream.close()
                logger.debug("Downloaded part $index: ${bytes.size} bytes")
                bytes
            }
            
            // Concatenate all parts
            val totalSize = parts.sumOf { it.size.toLong() }
            logger.info("Concatenating ${parts.size} parts: totalSize=$totalSize bytes")
            val combinedBytes = ByteArray(totalSize.toInt())
            var offset = 0
            parts.forEach { part ->
                part.copyInto(combinedBytes, offset)
                offset += part.size
            }
            
            // Upload the final combined object
            logger.info("Uploading final object: $bucket/$destinationKey (size: $totalSize bytes)")
            putObject(
                bucket = bucket,
                objectKey = destinationKey,
                data = combinedBytes,
                contentType = "application/octet-stream",
                size = totalSize
            )
            
            logger.info("Successfully merged ${sourceKeys.size} parts into: $bucket/$destinationKey")
            
            // Verify destination object was created
            if (!objectExists(bucket, destinationKey)) {
                throw IllegalStateException("Merged object was not created: $bucket/$destinationKey")
            }
        } catch (e: MinioException) {
            logger.error("Failed to merge objects in MinIO: bucket=$bucket, destination=$destinationKey, sources=${sourceKeys.size} parts", e)
            throw RuntimeException("Failed to merge objects in MinIO: ${e.message}", e)
        } catch (e: Exception) {
            logger.error("Unexpected error merging objects in MinIO: bucket=$bucket, destination=$destinationKey", e)
            throw RuntimeException("Failed to merge objects in MinIO: ${e.message}", e)
        }
    }

    /**
     * Calculates SHA-256 checksum of an object
     * @param bucket Bucket name
     * @param objectKey Object key
     * @return SHA-256 checksum as hex string
     */
    fun calculateChecksum(bucket: String = defaultBucket, objectKey: String): String {
        return try {
            val inputStream = getObject(bucket, objectKey)
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(8192)
            var bytesRead: Int
            
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                digest.update(buffer, 0, bytesRead)
            }
            inputStream.close()
            
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            logger.error("Failed to calculate checksum for object: $bucket/$objectKey", e)
            throw RuntimeException("Failed to calculate checksum", e)
        }
    }

    /**
     * Generates a part key for temporary chunk storage
     * Format: uploads/{uploadId}/parts/{partIndex}
     * @param uploadId Upload ID
     * @param partIndex Part index (0-based)
     * @return Object key for the part
     */
    fun generatePartKey(uploadId: UUID, partIndex: Int): String {
        return "uploads/$uploadId/parts/$partIndex"
    }

    /**
     * Generates a final object key for completed uploads
     * Format: uploads/{yyyy}/{MM}/{uploadId}/{sanitized-filename}
     * @param uploadId Upload ID
     * @param filename Original filename
     * @return Object key for the final object
     */
    fun generateFinalKey(uploadId: UUID, filename: String): String {
        val now = LocalDate.now()
        val year = now.year
        val month = String.format("%02d", now.monthValue)
        
        // Sanitize filename: remove path separators and special characters
        val sanitizedFilename = filename
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace("..", "_")
            .trim()
        
        return "uploads/$year/$month/$uploadId/$sanitizedFilename"
    }

    /**
     * Generates a versioned object key for file versions
     * Format: uploads/{fileId}/v{versionNumber}/{sanitized-filename}
     * @param fileId File ID
     * @param versionNumber Version number
     * @param filename Original filename
     * @return Object key for the versioned object
     */
    fun generateVersionKey(fileId: UUID, versionNumber: Int, filename: String): String {
        // Sanitize filename: remove path separators and special characters
        val sanitizedFilename = filename
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace("..", "_")
            .trim()
        
        return "uploads/$fileId/v$versionNumber/$sanitizedFilename"
    }

    /**
     * Gets the default bucket name
     */
    fun getDefaultBucket(): String = defaultBucket
}

