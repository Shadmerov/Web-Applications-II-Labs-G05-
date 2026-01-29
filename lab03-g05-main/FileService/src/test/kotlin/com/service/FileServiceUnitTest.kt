package com.service

import com.entity.File
import com.entity.FileVersion
import com.entity.Upload
import com.repository.FileRepository
import com.repository.FileVersionRepository
import com.storage.StorageService
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.*
import java.util.*

class FileServiceUnitTest {

    private lateinit var fileRepository: FileRepository
    private lateinit var fileVersionRepository: FileVersionRepository
    private lateinit var storageService: StorageService
    private lateinit var fileService: FileService

    @BeforeEach
    fun setUp() {
        fileRepository = mock()
        fileVersionRepository = mock()
        storageService = mock()
        fileService = FileService(fileRepository, fileVersionRepository)
    }

    @Test
    fun `createFileFromUpload creates file and version`() {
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

        // Simulate storage generateVersionKey
        whenever(storageService.generateVersionKey(any(), eq(1), any())).thenAnswer {
            val fileId = it.arguments[0] as UUID
            "uploads/$fileId/v1/${it.arguments[2]}"
        }

        // Simulate saving FileVersion returns a saved version with id
        whenever(fileVersionRepository.save(any())).thenAnswer { invocation ->
            val v = invocation.arguments[0] as FileVersion
            v.copy(id = UUID.randomUUID())
        }

        val result = fileService.createFileFromUpload(upload, ownerId, storageService)

        assertNotNull(result.id)
        assertNotNull(result.currentVersion)
        assertEquals(1, result.currentVersion?.versionNumber)
        assertEquals(upload.filename, result.currentVersion?.filename)

        verify(fileRepository, atLeast(2)).save(any())
        verify(fileVersionRepository).save(any())
    }
}

