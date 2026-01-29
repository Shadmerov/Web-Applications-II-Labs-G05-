package com.security

import com.client.UserServiceClient
import com.client.UserServiceClient.UserDTO
import com.entity.File
import com.entity.FileShare
import com.model.SharePermission
import com.repository.FileRepository
import com.repository.FileShareRepository
import com.repository.UploadRepository
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.*
import java.util.*

class FileAccessServiceTest {

    private lateinit var authHelper: AuthenticationHelper
    private lateinit var fileRepository: FileRepository
    private lateinit var fileShareRepository: FileShareRepository
    private lateinit var uploadRepository: UploadRepository
    private lateinit var userServiceClient: UserServiceClient
    private lateinit var fileAccessService: FileAccessService

    @BeforeEach
    fun setUp() {
        authHelper = mock()
        fileRepository = mock()
        fileShareRepository = mock()
        uploadRepository = mock()
        userServiceClient = mock()
        fileAccessService = FileAccessService(authHelper, fileRepository, fileShareRepository, uploadRepository, userServiceClient)
    }

    @Test
    fun `canReadFile returns true for admin`() {
        whenever(authHelper.getCurrentUserId()).thenReturn(UUID.randomUUID())
        whenever(authHelper.isAdmin()).thenReturn(true)

        assertTrue(fileAccessService.canReadFile(UUID.randomUUID()))
    }

    @Test
    fun `canReadFile returns true for owner`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = userId)

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))

        assertTrue(fileAccessService.canReadFile(fileId))
    }

    @Test
    fun `canReadFile returns true for shared user`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val share = FileShare(file = file, sharedWithUserId = userId, permission = SharePermission.READ)

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFileIdAndSharedWithUserId(fileId, userId)).thenReturn(share)

        assertTrue(fileAccessService.canReadFile(fileId))
    }

    @Test
    fun `canReadFile returns true for same department`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID(), department = "IT")
        val userDTO = UserDTO(
            id = userId, 
            fullName = "Test", 
            email = "test@test.com", 
            organization = "Org", 
            role = "staff", 
            department = "IT",
            storageQuota = null,
            notes = null,
            createdAt = "",
            updatedAt = ""
        )

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFileIdAndSharedWithUserId(fileId, userId)).thenReturn(null)
        whenever(userServiceClient.getUser(userId)).thenReturn(userDTO)

        assertTrue(fileAccessService.canReadFile(fileId))
    }

    @Test
    fun `canReadFile returns false for different department`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID(), department = "IT")
        val userDTO = UserDTO(
            id = userId, 
            fullName = "Test", 
            email = "test@test.com", 
            organization = "Org", 
            role = "staff", 
            department = "HR",
            storageQuota = null,
            notes = null,
            createdAt = "",
            updatedAt = ""
        )

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFileIdAndSharedWithUserId(fileId, userId)).thenReturn(null)
        whenever(userServiceClient.getUser(userId)).thenReturn(userDTO)

        assertFalse(fileAccessService.canReadFile(fileId))
    }

    @Test
    fun `canWriteFile returns true for manager in same department`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID(), department = "IT")
        val userDTO = UserDTO(
            id = userId, 
            fullName = "Test", 
            email = "test@test.com", 
            organization = "Org", 
            role = "manager", 
            department = "IT",
            storageQuota = null,
            notes = null,
            createdAt = "",
            updatedAt = ""
        )

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(authHelper.hasRole("manager")).thenReturn(true)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFileIdAndSharedWithUserId(fileId, userId)).thenReturn(null)
        whenever(userServiceClient.getUser(userId)).thenReturn(userDTO)

        assertTrue(fileAccessService.canWriteFile(fileId))
    }

    @Test
    fun `canWriteFile returns false for staff in same department`() {
        val userId = UUID.randomUUID()
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID(), department = "IT")
        val userDTO = UserDTO(
            id = userId, 
            fullName = "Test", 
            email = "test@test.com", 
            organization = "Org", 
            role = "staff", 
            department = "IT",
            storageQuota = null,
            notes = null,
            createdAt = "",
            updatedAt = ""
        )

        whenever(authHelper.getCurrentUserId()).thenReturn(userId)
        whenever(authHelper.isAdmin()).thenReturn(false)
        whenever(authHelper.hasRole("manager")).thenReturn(false)
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFileIdAndSharedWithUserId(fileId, userId)).thenReturn(null)

        assertFalse(fileAccessService.canWriteFile(fileId))
    }
}
