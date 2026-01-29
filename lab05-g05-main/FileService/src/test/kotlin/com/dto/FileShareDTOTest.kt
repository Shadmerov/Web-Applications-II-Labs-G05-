package com.dto

import com.entity.File
import com.entity.FileShare
import com.model.SharePermission
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class FileShareDTOTest {
    @Test
    fun `fromEntity maps fields correctly`() {
        val fileId = UUID.randomUUID()
        val shareId = UUID.randomUUID()
        val now = Instant.now()

        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val share = FileShare(
            id = shareId,
            file = file,
            sharedWithUserId = UUID.randomUUID(),
            permission = SharePermission.READ,
            createdAt = now,
            updatedAt = now
        )

        val dto = FileShareDTO.fromEntity(share)

        assertEquals(shareId, dto.id)
        assertEquals(fileId, dto.fileId)
        assertEquals(share.sharedWithUserId, dto.sharedWithUserId)
        assertEquals(SharePermission.READ, dto.permission)
        assertEquals(now, dto.createdAt)
    }

    @Test
    fun `fromEntity maps metadata from upload`() {
        val fileId = UUID.randomUUID()
        val shareId = UUID.randomUUID()
        val now = Instant.now()

        val file = File(id = fileId, ownerId = UUID.randomUUID())
        val share = FileShare(
            id = shareId,
            file = file,
            sharedWithUserId = UUID.randomUUID(),
            permission = SharePermission.READ,
            createdAt = now,
            updatedAt = now
        )
        
        val upload = com.entity.Upload(
            id = UUID.randomUUID(),
            filename = "test.pdf",
            contentType = "application/pdf",
            size = 1024,
            bucket = "test",
            status = com.model.UploadStatus.COMPLETED
        )

        val dto = FileShareDTO.fromEntity(share, upload)

        assertEquals("test.pdf", dto.fileName)
        assertEquals("application/pdf", dto.contentType)
        assertEquals(1024L, dto.size)
    }
}
