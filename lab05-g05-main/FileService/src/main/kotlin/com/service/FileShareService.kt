package com.service

import com.client.UserServiceClient
import com.entity.File
import com.entity.FileShare
import com.exception.FileNotFoundException
import com.exception.FileShareNotFoundException
import com.model.SharePermission
import com.repository.FileRepository
import com.repository.FileShareRepository
import com.repository.UploadRepository
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID
import org.springframework.data.repository.findByIdOrNull

/**
 * Service layer for file sharing operations
 */
@Service
class FileShareService(
    private val fileRepository: FileRepository,
    private val fileShareRepository: FileShareRepository,
    private val userServiceClient: UserServiceClient,
    private val uploadRepository: UploadRepository
) {
    private val logger = LoggerFactory.getLogger(FileShareService::class.java)

    /**
     * Share a file with a user
     */
    @Transactional
    fun shareFile(fileId: UUID, userId: UUID, permission: SharePermission): FileShare {
        logger.info("Sharing file: fileId={}, userId={}, permission={}", fileId, userId, permission)
        
        // Verify file exists
        // First try to find by File ID
        var file = fileRepository.findById(fileId).orElse(null)
        
        // If not found, check if it's an Upload ID (since listFiles returns Upload IDs)
        if (file == null) {
            val upload = uploadRepository.findById(fileId).orElse(null)
            if (upload != null && upload.file != null) {
                file = upload.file
                logger.info("Resolved Upload ID {} to File ID {}", fileId, file!!.id)
            } else {
                throw FileNotFoundException("File with ID $fileId not found")
            }
        }
        
        // Verify user exists in UserDetailService
        if (!userServiceClient.userExists(userId)) {
            logger.warn("User not found in UserDetailService: userId={}", userId)
            throw IllegalArgumentException("User with ID $userId does not exist")
        }
        
        // Check if share already exists
        val existingShare = fileShareRepository.findByFileAndSharedWithUserId(file, userId)
        if (existingShare != null) {
            logger.info("Share already exists, updating permission: shareId={}", existingShare.id)
            existingShare.permission = permission
            val updatedShare = fileShareRepository.save(existingShare)
            logger.info("Updated share permission: shareId={}, permission={}", updatedShare.id, permission)
            return updatedShare
        }
        
        // Create new share
        val share = FileShare(
            id = null,
            file = file,
            sharedWithUserId = userId,
            permission = permission
        )
        
        val savedShare = fileShareRepository.save(share)
        logger.info("Created file share: shareId={}, fileId={}, userId={}, permission={}", 
            savedShare.id, fileId, userId, permission)
        
        return savedShare
    }

    /**
     * Get all shares for a file
     */
    @Transactional(readOnly = true)
    fun getFileShares(fileId: UUID, page: Int = 0, size: Int = 20): Page<FileShare> {
        logger.debug("Getting shares for file: fileId={}, page={}, size={}", fileId, page, size)
        
        val file = fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }
        
        val pageable = PageRequest.of(page, size)
        return fileShareRepository.findByFile(file, pageable)
    }

    /**
     * Get all files shared with a user
     */
    @Transactional(readOnly = true)
    fun getFilesSharedWithUser(userId: UUID, page: Int = 0, size: Int = 20): Page<FileShare> {
        logger.debug("Getting files shared with user: userId={}, page={}, size={}", userId, page, size)
        
        val pageable = PageRequest.of(page, size)
        return fileShareRepository.findBySharedWithUserId(userId, pageable)
    }

    /**
     * Remove a share
     */
    @Transactional
    fun removeShare(fileId: UUID, shareId: UUID) {
        logger.info("Removing share: fileId={}, shareId={}", fileId, shareId)
        
        val file = fileRepository.findById(fileId)
            .orElseThrow { FileNotFoundException("File with ID $fileId not found") }
        
        val share = fileShareRepository.findById(shareId)
            .orElseThrow { FileShareNotFoundException("Share with ID $shareId not found") }
        
        // Verify share belongs to the file
        if (share.file.id != file.id) {
            throw IllegalArgumentException("Share $shareId does not belong to file $fileId")
        }
        
        fileShareRepository.delete(share)
        logger.info("Removed share: shareId={}, fileId={}", shareId, fileId)
    }

    /**
     * Check if a user has access to a file (owner or shared)
     */
    @Transactional(readOnly = true)
    fun hasAccess(fileId: UUID, userId: UUID, requiredPermission: SharePermission? = null): Boolean {
        val file = fileRepository.findById(fileId).orElse(null) ?: return false
        
        // Owner has full access
        if (file.ownerId == userId) {
            return true
        }
        
        // Check shares
        val share = fileShareRepository.findByFileAndSharedWithUserId(file, userId) ?: return false
        
        // If no specific permission required, any share grants access
        if (requiredPermission == null) {
            return true
        }
        
        // Check permission level
        return when (requiredPermission) {
            SharePermission.READ -> share.permission == SharePermission.READ || share.permission == SharePermission.WRITE
            SharePermission.WRITE -> share.permission == SharePermission.WRITE
        }
    }

    /**
     * Delete all shares for a file
     */
    @Transactional
    fun deleteAllShares(fileId: UUID) {
        logger.info("Deleting all shares for file: fileId={}", fileId)
        val file = fileRepository.findById(fileId).orElse(null)
        if (file != null) {
            fileShareRepository.deleteByFile(file)
            logger.info("Deleted all shares for file: fileId={}", fileId)
        }
    }

    /**
     * Get a share by ID
     */
    @Transactional(readOnly = true)
    fun getShare(shareId: UUID): FileShare {
        return fileShareRepository.findById(shareId)
            .orElseThrow { FileShareNotFoundException("Share with ID $shareId not found") }
    }
}

