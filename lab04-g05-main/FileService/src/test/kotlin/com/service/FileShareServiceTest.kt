package com.service

import com.client.UserServiceClient
import com.entity.File
import com.entity.FileShare
import com.exception.FileNotFoundException
import com.exception.FileShareNotFoundException
import com.model.SharePermission
import com.repository.FileRepository
import com.repository.FileShareRepository
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.*
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import java.util.*

class FileShareServiceTest {
    
    private lateinit var fileRepository: FileRepository
    private lateinit var fileShareRepository: FileShareRepository
    private lateinit var userServiceClient: UserServiceClient
    private lateinit var uploadRepository: com.repository.UploadRepository
    private lateinit var fileShareService: FileShareService
    
    @BeforeEach
    fun setUp() {
        fileRepository = mock()
        fileShareRepository = mock()
        userServiceClient = mock()
        uploadRepository = mock()
        fileShareService = FileShareService(fileRepository, fileShareRepository, userServiceClient, uploadRepository)
    }
    
    @Test
    fun `shareFile should create new share when user exists`() {
        // Given
        val fileId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(userServiceClient.userExists(userId)).thenReturn(true)
        whenever(fileShareRepository.findByFileAndSharedWithUserId(file, userId)).thenReturn(null)
        
        val savedShare = FileShare(
            id = UUID.randomUUID(),
            file = file,
            sharedWithUserId = userId,
            permission = SharePermission.READ
        )
        whenever(fileShareRepository.save(any())).thenReturn(savedShare)
        
        // When
        val result = fileShareService.shareFile(fileId, userId, SharePermission.READ)
        
        // Then
        assertNotNull(result)
        assertEquals(userId, result.sharedWithUserId)
        assertEquals(SharePermission.READ, result.permission)
        verify(userServiceClient).userExists(userId)
        verify(fileShareRepository).save(any())
    }
    
    @Test
    fun `shareFile should throw exception when file not found`() {
        // Given
        val fileId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.empty())
        
        // When/Then
        assertThrows<FileNotFoundException> {
            fileShareService.shareFile(fileId, userId, SharePermission.READ)
        }
        
        verify(fileRepository).findById(fileId)
        verify(userServiceClient, never()).userExists(any())
    }
    
    @Test
    fun `shareFile should throw exception when user does not exist`() {
        // Given
        val fileId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(userServiceClient.userExists(userId)).thenReturn(false)
        
        // When/Then
        val exception = assertThrows<IllegalArgumentException> {
            fileShareService.shareFile(fileId, userId, SharePermission.READ)
        }
        
        assertTrue(exception.message!!.contains("does not exist"))
        verify(userServiceClient).userExists(userId)
        verify(fileShareRepository, never()).save(any())
    }
    
    @Test
    fun `shareFile should update existing share`() {
        // Given
        val fileId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val existingShare = FileShare(
            id = UUID.randomUUID(),
            file = file,
            sharedWithUserId = userId,
            permission = SharePermission.READ
        )
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(userServiceClient.userExists(userId)).thenReturn(true)
        whenever(fileShareRepository.findByFileAndSharedWithUserId(file, userId)).thenReturn(existingShare)
        whenever(fileShareRepository.save(existingShare)).thenReturn(existingShare)
        
        // When
        val result = fileShareService.shareFile(fileId, userId, SharePermission.WRITE)
        
        // Then
        assertEquals(SharePermission.WRITE, existingShare.permission)
        assertEquals(SharePermission.WRITE, result.permission)
        verify(fileShareRepository).save(existingShare)
    }
    
    @Test
    fun `getFileShares should return paginated shares`() {
        // Given
        val fileId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val shares = listOf(
            FileShare(id = UUID.randomUUID(), file = file, sharedWithUserId = UUID.randomUUID(), permission = SharePermission.READ),
            FileShare(id = UUID.randomUUID(), file = file, sharedWithUserId = UUID.randomUUID(), permission = SharePermission.WRITE)
        )
        val pageable = PageRequest.of(0, 20)
        val page = PageImpl(shares, pageable, 2)
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findByFile(file, pageable)).thenReturn(page)
        
        // When
        val result = fileShareService.getFileShares(fileId, 0, 20)
        
        // Then
        assertEquals(2, result.content.size)
        verify(fileShareRepository).findByFile(file, pageable)
    }
    
    @Test
    fun `removeShare should delete share when exists`() {
        // Given
        val fileId = UUID.randomUUID()
        val shareId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val share = FileShare(
            id = shareId,
            file = file,
            sharedWithUserId = UUID.randomUUID(),
            permission = SharePermission.READ
        )
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findById(shareId)).thenReturn(Optional.of(share))
        doNothing().whenever(fileShareRepository).delete(share)
        
        // When
        fileShareService.removeShare(fileId, shareId)
        
        // Then
        verify(fileRepository).findById(fileId)
        verify(fileShareRepository).findById(shareId)
        verify(fileShareRepository).delete(share)
    }
    
    @Test
    fun `removeShare should throw exception when share not found`() {
        // Given
        val fileId = UUID.randomUUID()
        val shareId = UUID.randomUUID()
        val file = File(id = fileId, ownerId = UUID.randomUUID())
        
        whenever(fileRepository.findById(fileId)).thenReturn(Optional.of(file))
        whenever(fileShareRepository.findById(shareId)).thenReturn(Optional.empty())
        
        // When/Then
        assertThrows<FileShareNotFoundException> {
            fileShareService.removeShare(fileId, shareId)
        }
        
        verify(fileRepository).findById(fileId)
        verify(fileShareRepository).findById(shareId)
        verify(fileShareRepository, never()).delete(any())
    }
}


