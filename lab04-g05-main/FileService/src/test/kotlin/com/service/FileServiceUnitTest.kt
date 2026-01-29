package com.service

import com.entity.File
import com.entity.Upload
import com.repository.FileRepository
import com.storage.StorageService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.*
import java.util.*

class FileServiceUnitTest {

    private lateinit var fileRepository: FileRepository
    private lateinit var storageService: StorageService
    private lateinit var fileService: FileService

    @BeforeEach
    fun setUp() {
        fileRepository = mock()
        storageService = mock()
        fileService = FileService(fileRepository)
    }

    @Test
    fun `createFileFromUpload creates file`() {
        val uploadId = UUID.randomUUID()
        val ownerId = UUID.randomUUID()

        val upload = Upload(
            id = uploadId,
            filename = "test.txt",
            contentType = "text/plain",
            size = 123,
            status = com.model.UploadStatus.COMPLETED,
            bucket = "test-bucket",
            totalOffset = 123,
            partCount = 1,
            objectKey = "uploads/final/$uploadId/test.txt",
            checksum = "abc123"
        )

        // Simulate saving File returns an entity with generated ID
        whenever(fileRepository.save(any())).thenAnswer { invocation ->
            val f = invocation.arguments[0] as File
            f.copy(id = UUID.randomUUID())
        }

        val result = fileService.createFileFromUpload(upload, ownerId, storageService)

        assertNotNull(result.id)
        assertEquals(ownerId, result.ownerId)

        verify(fileRepository).save(any())
    }
}

