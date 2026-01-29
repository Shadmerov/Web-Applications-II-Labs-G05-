package com.security

import com.entity.File
import com.entity.Upload
import com.model.SharePermission
import com.repository.FileRepository
import com.repository.FileShareRepository
import com.repository.UploadRepository
import org.slf4j.LoggerFactory
import org.springframework.data.repository.findByIdOrNull
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import java.util.UUID

import com.client.UserServiceClient

/**
 * Service for enforcing Access Control Lists (ACL) on file resources
 * Combines RBAC with fine-grained resource-level permissions
 */
@Service
class FileAccessService(
    private val authHelper: AuthenticationHelper,
    private val fileRepository: FileRepository,
    private val fileShareRepository: FileShareRepository,
    private val uploadRepository: UploadRepository,
    private val userServiceClient: UserServiceClient
) {
    private val logger = LoggerFactory.getLogger(FileAccessService::class.java)
    
    private fun resolveFile(id: UUID): File? {
        val file = fileRepository.findByIdOrNull(id)
        if (file != null) return file
        
        val upload = uploadRepository.findByIdOrNull(id)
        return upload?.file
    }

    private fun getUserDepartment(userId: UUID): String? {
        return try {
            userServiceClient.getUser(userId)?.department
        } catch (e: Exception) {
            logger.error("Failed to fetch user department for user $userId", e)
            null
        }
    }
    
    /**
     * Check if current user can read a file
     * Allowed if: owner, admin, shared, or same department (Manager/Staff)
     */
    fun canReadFile(fileId: UUID): Boolean {
        val currentUserId = authHelper.getCurrentUserId() ?: return false
        
        // Admins can read any file
        if (authHelper.isAdmin()) {
            return true
        }
        
        val file = resolveFile(fileId) ?: return false
        
        // Owner can always read
        if (file.ownerId == currentUserId) {
            return true
        }
        
        // Check if file is shared with user
        val share = fileShareRepository.findByFileIdAndSharedWithUserId(file.id!!, currentUserId)
        if (share != null) return true

        // Check Department Access (Manager and Staff)
        if (file.department != null) {
            val userDepartment = getUserDepartment(currentUserId)
            if (userDepartment == file.department) {
                return true
            }
        }

        return false
    }
    
    /**
     * Check if current user can write/update a file
     * Allowed if: owner, admin, shared, or same department (Manager only)
     */
    fun canWriteFile(fileId: UUID): Boolean {
        val currentUserId = authHelper.getCurrentUserId() ?: return false
        
        // Admins can write any file
        if (authHelper.isAdmin()) {
            return true
        }
        
        val file = resolveFile(fileId) ?: return false
        
        // Owner can always write
        if (file.ownerId == currentUserId) {
            return true
        }
        
        // Check if file is shared with user
        val share = fileShareRepository.findByFileIdAndSharedWithUserId(file.id!!, currentUserId)
        if (share != null) return true // Assuming shared implies write for now, or check permission

        // Check Department Access (Manager only)
        if (authHelper.hasRole("manager") && file.department != null) {
            val userDepartment = getUserDepartment(currentUserId)
            if (userDepartment == file.department) {
                return true
            }
        }

        return false
    }
    
    /**
     * Check if current user can delete a file
     * Allowed if: owner, admin, or same department (Manager only)
     */
    fun canDeleteFile(fileId: UUID): Boolean {
        val currentUserId = authHelper.getCurrentUserId()
        if (currentUserId == null) {
            logger.warn("canDeleteFile: currentUserId is null")
            return false
        }
        
        // Admins can delete any file
        if (authHelper.isAdmin()) {
            logger.debug("canDeleteFile: User {} is admin, allowing delete", currentUserId)
            return true
        }

        val file = resolveFile(fileId) ?: return false

        // Owner can delete
        if (file.ownerId == currentUserId) {
            return true
        }

        // Manager can delete department files
        if (authHelper.hasRole("manager") && file.department != null) {
            val userDepartment = getUserDepartment(currentUserId)
            if (userDepartment == file.department) {
                return true
            }
        }
        
        return false
    }
    
    /**
     * Check if current user can manage shares of a file
     * Allowed if: owner, admin, or manager (manager can share departmental files)
     */
    fun canManageShares(fileId: UUID): Boolean {
        val currentUserId = authHelper.getCurrentUserId() ?: return false
        
        // Admins can manage any file's shares
        if (authHelper.isAdmin()) {
            return true
        }
        
        val file = resolveFile(fileId) ?: return false
        
        // Owner can always manage shares
        if (file.ownerId == currentUserId) {
            return true
        }
        
        // Managers can manage shares for departmental files
        if (authHelper.hasRole("manager") && file.department != null) {
            val userDepartment = getUserDepartment(currentUserId)
            if (userDepartment == file.department) {
                return true
            }
        }
        
        return false
    }
    
    /**
     * Enforce read access - throws AccessDeniedException if not allowed
     */
    fun enforceReadAccess(fileId: UUID) {
        if (!canReadFile(fileId)) {
            logger.warn("Access denied: User {} attempted to read file {}", 
                authHelper.getCurrentUsername(), fileId)
            throw AccessDeniedException("You do not have permission to access this file")
        }
    }
    
    /**
     * Enforce write access - throws AccessDeniedException if not allowed
     */
    fun enforceWriteAccess(fileId: UUID) {
        if (!canWriteFile(fileId)) {
            logger.warn("Access denied: User {} attempted to write file {}", 
                authHelper.getCurrentUsername(), fileId)
            throw AccessDeniedException("You do not have permission to modify this file")
        }
    }
    
    /**
     * Enforce delete access - throws AccessDeniedException if not allowed
     */
    fun enforceDeleteAccess(fileId: UUID) {
        if (!canDeleteFile(fileId)) {
            logger.warn("Access denied: User {} attempted to delete file {}", 
                authHelper.getCurrentUsername(), fileId)
            throw AccessDeniedException("You do not have permission to delete this file")
        }
    }
    
    /**
     * Enforce share management access - throws AccessDeniedException if not allowed
     */
    fun enforceShareManagementAccess(fileId: UUID) {
        if (!canManageShares(fileId)) {
            logger.warn("Access denied: User {} attempted to manage shares for file {}", 
                authHelper.getCurrentUsername(), fileId)
            throw AccessDeniedException("You do not have permission to manage shares for this file")
        }
    }
    
    /**
     * Get the current user's ID or throw exception if not authenticated
     */
    fun getCurrentUserIdOrThrow(): UUID {
        return authHelper.getCurrentUserId() 
            ?: throw AccessDeniedException("User is not authenticated")
    }
}
