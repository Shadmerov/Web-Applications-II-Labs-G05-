package com.service

import com.entity.File
import com.entity.Upload
import com.model.UploadStatus
import com.repository.FileRepository
import com.repository.UploadRepository
import com.storage.StorageService
import com.client.UserServiceClient
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.*
import java.util.*
import org.springframework.data.repository.findByIdOrNull

class UploadServiceUnitTest {

    private lateinit var uploadRepository: UploadRepository
    private lateinit var storageService: StorageService
    private lateinit var fileService: FileService
    private lateinit var fileRepository: FileRepository
    private lateinit var authHelper: com.security.AuthenticationHelper
    private lateinit var userServiceClient: UserServiceClient
    private lateinit var uploadService: UploadService

    @BeforeEach
    fun setUp() {
        uploadRepository = mock()
        storageService = mock()
        fileService = mock()
        fileRepository = mock()
        authHelper = mock()
        userServiceClient = mock()

        // maxUploadSize and defaultOwnerId aren't important for merge test
        uploadService = UploadService(uploadRepository, storageService, fileService, fileRepository, authHelper, userServiceClient, 104857600L, null)
    }

    @Test
    fun `mergeUploadParts creates file and links upload for new upload`() {
        val uploadId = UUID.fromString("00000000-0000-0000-0000-000000000010")
        val ownerId = UUID.fromString("00000000-0000-0000-0000-000000000011")

        val upload = Upload(
            id = uploadId,
            filename = "myfile.txt",
            contentType = "text/plain",
            size = 10,
            status = UploadStatus.COMPLETED,
            bucket = "test-bucket",
            totalOffset = 10,
            partCount = 2,
            metadata = mapOf("ownerId" to ownerId.toString())
        )

        whenever(uploadRepository.findById(uploadId)).thenReturn(Optional.of(upload))
        whenever(uploadRepository.save(any<Upload>())).thenAnswer { invocation -> invocation.arguments[0] as Upload }

        // Part keys generation and existence
        whenever(storageService.generatePartKey(uploadId, 0)).thenReturn("uploads/$uploadId/parts/0")
        whenever(storageService.generatePartKey(uploadId, 1)).thenReturn("uploads/$uploadId/parts/1")
        // Parts exist and final object will exist
        whenever(storageService.objectExists(any(), any())).thenReturn(true)

        // Final key generation
        whenever(storageService.generateFinalKey(uploadId, "myfile.txt")).thenReturn("uploads/final/$uploadId/myfile.txt")

        // Compose and checksum
        doNothing().whenever(storageService).composeObject(any(), any(), any())
        whenever(storageService.calculateChecksum(any(), any())).thenReturn("deadbeef")

        // File creation from upload
        val createdFile = File(id = UUID.randomUUID(), ownerId = ownerId)
        whenever(fileService.createFileFromUpload(any(), eq(ownerId), eq(storageService))).thenReturn(createdFile)

        // Execute merge
        uploadService.mergeUploadParts(upload)

        // Verify compose was called
        verify(storageService).composeObject(eq("test-bucket"), eq("uploads/final/$uploadId/myfile.txt"), any())

        // Capture saved uploads and ensure upload was linked to created file and checksum/objectKey set
        val captor = argumentCaptor<Upload>()
        verify(uploadRepository, atLeastOnce()).save(captor.capture())
        val lastSaved = captor.allValues.last()

        assertEquals("deadbeef", lastSaved.checksum)
        assertNotNull(lastSaved.objectKey)
        assertNotNull(lastSaved.file)
        assertEquals(createdFile.id, lastSaved.file?.id)
    }
}

